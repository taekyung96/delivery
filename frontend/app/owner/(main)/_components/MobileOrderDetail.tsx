"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useMemo } from "react";
import { NoticeBox } from "@/components/common/NoticeBox";
import { OrderDetailContent } from "@/components/common/OrderDetailContent";
import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
import { PageLoading } from "@/components/common/PageLoading";
import { useToastBottomOffset } from "@/components/common/Toast";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { useOwnerOrders } from "@/components/layout/OwnerOrdersProvider";
import { PageBody } from "@/components/layout/PageBody";
import { useDesktopRedirect } from "@/hooks/useDesktopRedirect";
import { useNow } from "@/hooks/useNow";
import { useOrderDetail } from "@/hooks/useOrderDetail";
import type { OrderDetail } from "@/types/order";
import { OrderActionButtons } from "./OrderActionButtons";
import { useOrderActions } from "./useOrderActions";

/** 기본 조리 시간을 못 받았을 때의 값(백엔드 기본값과 같다). */
const FALLBACK_COOK_MINUTES = 30;

/** 모바일 주문 상세. 768px 이상이면 온 화면(보드·지난 주문)의 옆 패널로 보낸다. */
export function MobileOrderDetail({ orderId }: { orderId: number }) {
    const router = useRouter();
    // 지난 주문에서 왔으면 ?from=history가 붙어 있다
    const originPath =
        useSearchParams().get("from") === "history"
            ? "/owner/orders"
            : "/owner";
    useDesktopRedirect(`${originPath}?orderId=${orderId}`);
    const now = useNow();
    const {
        board,
        disconnected,
        reload,
        applyChange: applyBoardChange,
    } = useOwnerOrders();
    // 보드가 새로 조회될 때마다(알림·재연결) 상세도 다시 조회한다
    const { order, error, apply } = useOrderDetail(orderId, board);

    function applyChange(changed: OrderDetail) {
        applyBoardChange(changed);
        apply(changed);
    }
    const { actions, dialogs } = useOrderActions({
        defaultCookMinutes: board?.defaultCookMinutes ?? FALLBACK_COOK_MINUTES,
        onChanged: applyChange,
        onStale: () => void reload(),
        onFinished: (id) => {
            // 처리하는 사이 다른 화면으로 갔으면 옮기지 않는다
            if (window.location.pathname === `/owner/orders/${id}`) {
                router.replace(originPath);
            }
        },
    });

    const hasFooter = order?.status === "PAID" || order?.status === "COOKING";
    useToastBottomOffset(hasFooter);

    const status = order?.status;
    const statusLabel = order?.statusLabel;
    const badge = useMemo(
        () =>
            status && statusLabel ? (
                <span className="mr-2">
                    <OrderStatusBadge status={status} label={statusLabel} />
                </span>
            ) : undefined,
        [status, statusLabel],
    );
    useMobileTopBar({
        title: "주문 상세",
        backHref: originPath,
        action: badge,
    });

    if (!order) {
        return (
            <PageBody>
                {error ? (
                    <NoticeBox
                        variant="warn"
                        title="주문을 보여줄 수 없어요"
                        description={error}
                    />
                ) : (
                    <PageLoading message="주문을 불러오고 있어요" />
                )}
            </PageBody>
        );
    }

    return (
        <div className="flex flex-1 flex-col">
            <PageBody>
                <div className="flex flex-col gap-3">
                    {disconnected && (
                        <NoticeBox
                            variant="warn"
                            role="status"
                            title="연결이 끊겨 다시 연결하고 있어요"
                            description="연결될 때까지 새 주문이 늦게 보일 수 있어요"
                        />
                    )}
                    <OrderDetailContent order={order} now={now} card />
                </div>
            </PageBody>
            {hasFooter && (
                <div className="sticky bottom-0 flex flex-col gap-2 border-t border-border-default bg-white px-4 pt-3 pb-6">
                    <OrderActionButtons
                        order={order}
                        actions={actions}
                        size="large"
                    />
                    {order.status === "COOKING" && (
                        <p className="text-center text-caption text-text-tertiary">
                            조리를 시작한 주문은 손님이 취소할 수 없어요
                        </p>
                    )}
                </div>
            )}
            {dialogs}
        </div>
    );
}
