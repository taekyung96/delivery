"use client";

import { useEffect, useLayoutEffect, useRef } from "react";
import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
import { PageLoading } from "@/components/common/PageLoading";
import type { OrderDetail } from "@/types/order";
import { OrderActionButtons } from "./OrderActionButtons";
import { OrderDetailContent } from "./OrderDetailContent";
import type { OrderActions } from "./useOrderActions";

/** 화면에 보이는 대화상자가 있는지. 숨겨진 화면에 남은 것은 세지 않는다. */
function hasOpenDialog(): boolean {
    return Array.from(document.querySelectorAll('[aria-modal="true"]')).some(
        (element) => element.getClientRects().length > 0,
    );
}

interface OrderDetailPanelProps {
    order: OrderDetail | null;
    error: string | null;
    now: number;
    actions: OrderActions;
    onClose: () => void;
}

/** 태블릿·PC의 오른쪽 주문 상세 패널(400px). 보드는 그대로 쓸 수 있다. */
export function OrderDetailPanel({
    order,
    error,
    now,
    actions,
    onClose,
}: OrderDetailPanelProps) {
    const panelRef = useRef<HTMLElement>(null);
    const onCloseRef = useRef(onClose);
    useLayoutEffect(() => {
        onCloseRef.current = onClose;
    }, [onClose]);

    useEffect(() => {
        const previous = document.activeElement as HTMLElement | null;
        panelRef.current?.focus();
        function handleKeyDown(event: KeyboardEvent) {
            // 대화상자가 열려 있으면 Esc는 대화상자만 닫는다
            if (event.key === "Escape" && !hasOpenDialog()) {
                onCloseRef.current();
            }
        }
        document.addEventListener("keydown", handleKeyDown);
        return () => {
            document.removeEventListener("keydown", handleKeyDown);
            previous?.focus();
        };
    }, []);

    return (
        <aside
            ref={panelRef}
            tabIndex={-1}
            aria-labelledby="order-panel-title"
            className="fixed inset-y-0 right-0 z-40 hidden w-100 flex-col border-l border-border-default bg-white shadow-xl outline-none md:flex"
        >
            <div className="flex h-18 shrink-0 items-center gap-2 border-b border-bg-muted pr-3 pl-6">
                <h2
                    id="order-panel-title"
                    className="flex-1 text-heading font-bold"
                >
                    주문 상세
                </h2>
                {order && (
                    <OrderStatusBadge
                        status={order.status}
                        label={order.statusLabel}
                    />
                )}
                <button
                    type="button"
                    aria-label="닫기"
                    onClick={onClose}
                    className="flex size-11 shrink-0 items-center justify-center rounded-md text-text-secondary hover:bg-bg-muted"
                >
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-6"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        strokeLinecap="round"
                    >
                        <path d="M6 6l12 12M18 6L6 18" />
                    </svg>
                </button>
            </div>
            <div className="flex flex-1 flex-col overflow-y-auto px-6 py-5">
                {order ? (
                    <OrderDetailContent order={order} now={now} />
                ) : error ? (
                    <p
                        role="alert"
                        className="text-body-sm text-text-secondary"
                    >
                        {error}
                    </p>
                ) : (
                    <PageLoading message="주문을 불러오고 있어요" />
                )}
            </div>
            {order &&
                (order.status === "PAID" || order.status === "COOKING") && (
                    <div className="border-t border-bg-muted px-6 pt-4 pb-6">
                        <OrderActionButtons order={order} actions={actions} />
                    </div>
                )}
        </aside>
    );
}
