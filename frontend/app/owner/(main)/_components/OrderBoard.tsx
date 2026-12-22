"use client";

import { useRouter, useSearchParams } from "next/navigation";
import {
    useCallback,
    useEffect,
    useLayoutEffect,
    useRef,
    useState,
    type KeyboardEvent,
} from "react";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";
import { Spinner } from "@/components/common/Spinner";
import { useToast } from "@/components/common/Toast";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useNow } from "@/hooks/useNow";
import { useOrderSound } from "@/hooks/useOrderSound";
import { useOrderStream } from "@/hooks/useOrderStream";
import { messageOf } from "@/lib/api/client";
import { fetchMyMenus } from "@/lib/api/menu";
import { createTestOrder, fetchOrderBoard } from "@/lib/api/order";
import type { OrderBoard as Board, OrderDetail } from "@/types/order";
import { CookingOrderCard } from "./CookingOrderCard";
import { DoneOrderRow } from "./DoneOrderRow";
import { NewOrderCard } from "./NewOrderCard";
import {
    CountPill,
    ORDER_COLUMNS,
    OrderColumn,
    type OrderColumnKey,
} from "./OrderColumn";
import { OrderDetailPanel } from "./OrderDetailPanel";
import { OwnerOnboarding } from "./OwnerOnboarding";
import { BellIcon, SoundToggle } from "./SoundToggle";
import { useOrderActions } from "./useOrderActions";
import { useOrderDetail } from "./useOrderDetail";

const COLUMN_KEYS: OrderColumnKey[] = ["new", "cooking", "done"];
const DESKTOP_QUERY = "(min-width: 768px)";

/** 동작 결과를 다시 조회하기 전에 보드에 바로 반영한다. */
function applyOrder(board: Board, order: OrderDetail): Board {
    const others = (list: Board["newOrders"]) =>
        list.filter((item) => item.orderId !== order.orderId);
    const done = order.status === "COMPLETED" || order.status === "CANCELED";
    return {
        ...board,
        newOrders: others(board.newOrders),
        cookingOrders:
            order.status === "COOKING"
                ? [...others(board.cookingOrders), order]
                : others(board.cookingOrders),
        doneOrders: done
            ? [order, ...others(board.doneOrders)]
            : others(board.doneOrders),
    };
}

/** 주문 접수 보드. "/owner" 경로. 태블릿·PC의 상세는 "?orderId=" 옆 패널이다. */
export function OrderBoard() {
    const router = useRouter();
    const orderIdParam = useSearchParams().get("orderId");
    const orderId = orderIdParam === null ? null : Number(orderIdParam);
    const { showToast } = useToast();
    const { store, loading: storeLoading, error: storeError } = useOwnerStore();
    const storeId = store?.storeId;
    const now = useNow();
    const sound = useOrderSound();
    const playSound = sound.play;

    const [board, setBoard] = useState<Board | null>(null);
    const [boardError, setBoardError] = useState<string | null>(null);
    const [freshIds, setFreshIds] = useState<number[]>([]);
    const [announcement, setAnnouncement] = useState("");
    const sequenceRef = useRef(0);
    // 이미 본 새 주문. 처음 불러올 때(null)는 소리도 움직임도 없다
    const knownIdsRef = useRef<Set<number> | null>(null);

    const reload = useCallback(async () => {
        const sequence = ++sequenceRef.current;
        try {
            const result = await fetchOrderBoard();
            // 더 늦게 보낸 조회가 있으면 이 응답은 버린다
            if (sequence !== sequenceRef.current) {
                return;
            }
            const ids = result.newOrders.map((order) => order.orderId);
            const known = knownIdsRef.current;
            const arrived = known ? ids.filter((id) => !known.has(id)) : [];
            knownIdsRef.current = new Set([...(known ?? []), ...ids]);
            setBoard(result);
            setBoardError(null);
            if (arrived.length > 0) {
                setFreshIds((prev) => [...prev, ...arrived]);
                // 같은 문구는 다시 읽히지 않아 주문 번호를 함께 담는다
                const numbers = result.newOrders
                    .filter((order) => arrived.includes(order.orderId))
                    .map((order) => order.orderNo)
                    .join(", ");
                setAnnouncement(`새 주문이 들어왔어요 ${numbers}`);
                playSound();
            }
        } catch (err) {
            if (sequence === sequenceRef.current) {
                setBoardError(messageOf(err, "주문을 불러오지 못했어요"));
            }
        }
    }, [playSound]);

    useEffect(() => {
        // effect 안에서 바로 상태를 바꾸지 않게 다음 차례에 조회한다
        const timer = setTimeout(reload, 0);
        return () => clearTimeout(timer);
    }, [reload]);

    // 다시 돌아왔을 때 카드 움직임과 안내가 되풀이되지 않게 비운다
    useLayoutEffect(
        () => () => {
            setFreshIds([]);
            setAnnouncement("");
        },
        [],
    );

    const { disconnected } = useOrderStream(storeId != null, reload);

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
        setBoard((prev) => (prev ? applyOrder(prev, order) : prev));
        detail.apply(order);
        void reload();
    }
    const { actions, dialogs } = useOrderActions({
        defaultCookMinutes: board?.defaultCookMinutes ?? 30,
        onChanged: applyChange,
        onStale: () => void reload(),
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
                    {disconnected ? (
                        <NoticeBox
                            variant="warn"
                            role="status"
                            icon={<Spinner size="md" tone="warning" />}
                            title="연결이 끊겨 다시 연결하고 있어요"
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
                                        setFreshIds((prev) =>
                                            prev.filter(
                                                (id) => id !== order.orderId,
                                            ),
                                        )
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
                    actions={actions}
                    onClose={closeDetail}
                />
            )}
            {dialogs}
        </>
    );
}
