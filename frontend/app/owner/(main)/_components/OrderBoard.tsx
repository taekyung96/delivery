"use client";

import { useRouter, useSearchParams } from "next/navigation";
import {
    useEffect,
    useLayoutEffect,
    useState,
    type KeyboardEvent,
} from "react";
import { Button } from "@/components/common/Button";
import { CountPill } from "@/components/common/CountPill";
import { NoticeBox } from "@/components/common/NoticeBox";
import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";
import { Spinner } from "@/components/common/Spinner";
import { useToast } from "@/components/common/Toast";
import { OrderDetailPanel } from "@/components/common/OrderDetailPanel";
import { useOwnerOrders } from "@/components/layout/OwnerOrdersProvider";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { PageBody } from "@/components/layout/PageBody";
import { OwnerOnboarding } from "@/components/common/OwnerOnboarding";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useNow } from "@/hooks/useNow";
import { useOrderDetail } from "@/hooks/useOrderDetail";
import { messageOf } from "@/lib/api/client";
import { fetchMyMenus } from "@/lib/api/menu";
import { createTestOrder } from "@/lib/api/order";
import type { OrderDetail } from "@/types/order";
import { CookingOrderCard } from "./CookingOrderCard";
import { DoneOrderRow } from "./DoneOrderRow";
import { NewOrderCard } from "./NewOrderCard";
import { ORDER_COLUMNS, OrderColumn, type OrderColumnKey } from "./OrderColumn";
import { OrderActionButtons } from "./OrderActionButtons";
import { BellIcon, SoundToggle } from "./SoundToggle";
import { useOrderActions } from "./useOrderActions";

const COLUMN_KEYS: OrderColumnKey[] = ["new", "cooking", "done"];
const DESKTOP_QUERY = "(min-width: 768px)";

/** 주문 접수 보드. "/owner" 경로. 태블릿·PC의 상세는 "?orderId=" 옆 패널이다. */
export function OrderBoard() {
    const router = useRouter();
    const orderIdParam = useSearchParams().get("orderId");
    const orderId = orderIdParam === null ? null : Number(orderIdParam);
    const { showToast } = useToast();
    const { store, loading: storeLoading, error: storeError } = useOwnerStore();
    const storeId = store?.storeId;
    const now = useNow();
    const {
        board,
        error: boardError,
        disconnected,
        freshIds,
        announcement,
        sound,
        reload,
        applyChange: applyBoardChange,
        clearFresh,
    } = useOwnerOrders();

    // 다시 돌아왔을 때 카드 움직임과 안내가 되풀이되지 않게 비운다
    useLayoutEffect(() => () => clearFresh(), [clearFresh]);

    // 첫 사용 안내는 주문이 한 건도 없을 때만 필요해 그때만 메뉴를 확인한다
    const needsMenus = storeId != null && board?.hasAnyOrder === false;
    const [menuCount, setMenuCount] = useState<number | null>(null);
    const [menuFailed, setMenuFailed] = useState(false);
    useEffect(() => {
        if (!needsMenus) {
            return;
        }
        let active = true;
        fetchMyMenus()
            .then((menus) => {
                if (active) {
                    setMenuCount(menus.length);
                    setMenuFailed(false);
                }
            })
            .catch(() => {
                if (active) {
                    setMenuFailed(true);
                }
            });
        return () => {
            active = false;
        };
    }, [needsMenus]);

    const detail = useOrderDetail(orderId, board);
    function applyChange(order: OrderDetail) {
        applyBoardChange(order);
        detail.apply(order);
    }
    const { actions, dialogs } = useOrderActions({
        defaultCookMinutes: board?.defaultCookMinutes ?? 30,
        onChanged: applyChange,
        onStale: () => void reload(),
        onFinished: (id) => {
            // 처리하는 사이 다른 주문을 열었으면 그 패널은 그대로 둔다
            if (window.location.search === `?orderId=${id}`) {
                closeDetail();
            }
        },
    });

    const testAction = useAsyncAction();
    async function handleTestOrder() {
        try {
            await testAction.run(async () => {
                await createTestOrder();
                showToast({
                    variant: "success",
                    message: "테스트 주문을 보냈어요",
                });
                await reload();
            });
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "테스트 주문을 보내지 못했어요"),
            });
        }
    }

    const openDetail = (id: number) => {
        if (window.matchMedia(DESKTOP_QUERY).matches) {
            router.replace(`/owner?orderId=${id}`, { scroll: false });
        } else {
            router.push(`/owner/orders/${id}`);
        }
    };
    const closeDetail = () => router.replace("/owner", { scroll: false });

    // 옆 패널 주소를 모바일 폭에서 열면 상세 화면으로 보낸다
    useEffect(() => {
        if (orderId !== null && !window.matchMedia(DESKTOP_QUERY).matches) {
            router.replace(`/owner/orders/${orderId}`);
        }
    }, [orderId, router]);

    const [tab, setTab] = useState<OrderColumnKey>("new");
    function handleTabKey(event: KeyboardEvent<HTMLDivElement>) {
        const step =
            event.key === "ArrowRight" ? 1 : event.key === "ArrowLeft" ? -1 : 0;
        if (step === 0) {
            return;
        }
        const next =
            COLUMN_KEYS[
                (COLUMN_KEYS.indexOf(tab) + step + COLUMN_KEYS.length) %
                    COLUMN_KEYS.length
            ];
        setTab(next);
        document.getElementById(`order-tab-${next}`)?.focus();
    }

    const loading =
        storeLoading ||
        (!board && !boardError) ||
        (needsMenus && menuCount === null && !menuFailed);
    const onboarding =
        !loading &&
        !storeError &&
        board?.hasAnyOrder === false &&
        !menuFailed &&
        (!store || menuCount === 0 || !store.open);

    if (loading) {
        return (
            <>
                <PageHeader title="주문 접수" />
                <PageBody>
                    <SkeletonGroup
                        label="주문을 불러오는 중이에요"
                        className="grid gap-4 md:grid-cols-3"
                    >
                        {COLUMN_KEYS.map((key) => (
                            <Skeleton key={key} className="h-48 w-full" />
                        ))}
                    </SkeletonGroup>
                </PageBody>
            </>
        );
    }

    if (onboarding) {
        return (
            <>
                <PageHeader title="주문 접수" />
                <PageBody>
                    <OwnerOnboarding
                        hasStore={store !== null}
                        hasMenu={(menuCount ?? 0) > 0}
                        open={store?.open ?? false}
                    />
                </PageBody>
            </>
        );
    }

    if (!board) {
        return (
            <>
                <PageHeader title="주문 접수" />
                <PageBody>
                    <NoticeBox
                        variant="warn"
                        title="주문을 불러오지 못했어요"
                        description={boardError ?? ""}
                        action={
                            <Button
                                variant="warning"
                                size="medium"
                                onClick={() => void reload()}
                            >
                                다시 시도
                            </Button>
                        }
                    />
                </PageBody>
            </>
        );
    }

    const counts: Record<OrderColumnKey, number> = {
        new: board.newOrders.length,
        cooking: board.cookingOrders.length,
        done: board.doneOrders.length,
    };
    const soundToggle = (
        <SoundToggle enabled={sound.enabled} onToggle={sound.toggle} />
    );

    return (
        <>
            <PageHeader
                title="주문 접수"
                actions={
                    <div className="flex items-center gap-2">
                        {soundToggle}
                        <Button
                            variant="outline"
                            size="medium"
                            loading={testAction.pending}
                            disabled={!store}
                            onClick={handleTestOrder}
                        >
                            테스트 주문 보내기
                        </Button>
                    </div>
                }
            />
            <div
                role="tablist"
                aria-label="주문 상태"
                onKeyDown={handleTabKey}
                className="grid h-12 shrink-0 grid-cols-3 border-b border-border-default md:hidden"
            >
                {COLUMN_KEYS.map((key) => (
                    <button
                        key={key}
                        id={`order-tab-${key}`}
                        type="button"
                        role="tab"
                        aria-selected={tab === key}
                        aria-controls={`order-column-${key}`}
                        tabIndex={tab === key ? 0 : -1}
                        onClick={() => setTab(key)}
                        className={`flex items-center justify-center gap-1.5 border-b-2 text-body-sm ${
                            tab === key
                                ? "border-text-primary font-bold text-text-primary"
                                : "border-transparent font-medium text-text-secondary"
                        }`}
                    >
                        {ORDER_COLUMNS[key].title}
                        <CountPill
                            count={counts[key]}
                            highlight={key === "new"}
                        />
                    </button>
                ))}
            </div>
            <PageBody>
                <div className="flex max-w-360 flex-col gap-3 md:gap-4">
                    <p role="status" className="sr-only">
                        {announcement}
                    </p>
                    <div className="flex items-center justify-between gap-2 md:hidden">
                        {soundToggle}
                        <button
                            type="button"
                            disabled={!store || testAction.pending}
                            aria-busy={testAction.pending || undefined}
                            onClick={handleTestOrder}
                            className="flex min-h-12 items-center gap-2 px-3 text-caption font-bold text-text-secondary underline disabled:text-text-placeholder"
                        >
                            {testAction.pending && <Spinner size="sm" />}
                            테스트 주문 보내기
                        </button>
                    </div>
                    {storeError && (
                        <NoticeBox
                            variant="warn"
                            title="가게 정보를 불러오지 못했어요"
                            description={storeError}
                        />
                    )}
                    {disconnected || boardError ? (
                        <NoticeBox
                            variant="warn"
                            role="status"
                            icon={<Spinner size="md" tone="warning" />}
                            title={
                                disconnected
                                    ? "연결이 끊겨 다시 연결하고 있어요"
                                    : "주문을 다시 불러오고 있어요"
                            }
                            description="연결될 때까지 새 주문이 늦게 보일 수 있어요"
                        />
                    ) : (
                        !sound.enabled && (
                            <NoticeBox
                                variant="warn"
                                role="status"
                                icon={
                                    <BellIcon
                                        off
                                        className="hidden size-5 shrink-0 text-warning-text md:block"
                                    />
                                }
                                title="알림음이 꺼져 있어요"
                                description="새 주문이 와도 소리가 나지 않아요"
                                action={
                                    <Button
                                        variant="warning"
                                        size="medium"
                                        onClick={sound.toggle}
                                        aria-label="알림음 켜기"
                                    >
                                        <span>
                                            <span className="hidden md:inline">
                                                알림음{" "}
                                            </span>
                                            켜기
                                        </span>
                                    </Button>
                                }
                            />
                        )
                    )}
                    <div className="grid gap-4 md:grid-cols-3">
                        <OrderColumn
                            columnKey="new"
                            count={counts.new}
                            active={tab === "new"}
                        >
                            {board.newOrders.map((order, index) => (
                                <NewOrderCard
                                    key={order.orderId}
                                    order={order}
                                    now={now}
                                    latest={index === 0}
                                    fresh={freshIds.includes(order.orderId)}
                                    onAnimationEnd={() =>
                                        clearFresh(order.orderId)
                                    }
                                    onOpen={() => openDetail(order.orderId)}
                                    actions={actions}
                                />
                            ))}
                        </OrderColumn>
                        <OrderColumn
                            columnKey="cooking"
                            count={counts.cooking}
                            active={tab === "cooking"}
                        >
                            {board.cookingOrders.map((order) => (
                                <CookingOrderCard
                                    key={order.orderId}
                                    order={order}
                                    now={now}
                                    onOpen={() => openDetail(order.orderId)}
                                    actions={actions}
                                />
                            ))}
                        </OrderColumn>
                        <OrderColumn
                            columnKey="done"
                            count={counts.done}
                            active={tab === "done"}
                        >
                            {board.doneOrders.map((order) => (
                                <DoneOrderRow
                                    key={order.orderId}
                                    order={order}
                                    onOpen={() => openDetail(order.orderId)}
                                />
                            ))}
                        </OrderColumn>
                    </div>
                </div>
            </PageBody>
            {orderId !== null && (
                <OrderDetailPanel
                    order={detail.order}
                    error={detail.error}
                    now={now}
                    footer={
                        (detail.order?.status === "PAID" ||
                            detail.order?.status === "COOKING") && (
                            <OrderActionButtons
                                order={detail.order}
                                actions={actions}
                            />
                        )
                    }
                    onClose={closeDetail}
                />
            )}
            {dialogs}
        </>
    );
}
