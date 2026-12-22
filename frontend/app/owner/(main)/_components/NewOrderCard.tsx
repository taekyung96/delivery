import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
import { minutesBetween } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderSummary } from "@/types/order";
import { OrderActionButtons } from "./OrderActionButtons";
import type { OrderActions } from "./useOrderActions";

/** 이 시간 넘게 수락하지 않으면 강조한다. */
const WAITING_MINUTES = 3;

interface NewOrderCardProps {
    order: OrderSummary;
    now: number;
    /** 가장 최근 새 주문이면 깜빡이는 점을 둔다. */
    latest: boolean;
    /** 방금 들어온 주문이면 내려오며 나타난다. */
    fresh: boolean;
    onAnimationEnd: () => void;
    onOpen: () => void;
    actions: OrderActions;
}

/** 신규 주문 카드. */
export function NewOrderCard({
    order,
    now,
    latest,
    fresh,
    onAnimationEnd,
    onOpen,
    actions,
}: NewOrderCardProps) {
    const waited = minutesBetween(order.paidAt, now);
    const late = waited >= WAITING_MINUTES;
    return (
        <article
            onAnimationEnd={onAnimationEnd}
            className={`flex flex-col gap-2 overflow-hidden rounded-xl border-2 p-4 ${
                late
                    ? "border-warning-border bg-white"
                    : "border-primary bg-primary-surface"
            } ${fresh ? "motion-safe:animate-[card-in_240ms_ease-out]" : ""}`}
        >
            {late && (
                <p className="-mx-4 -mt-4 mb-1 bg-warning-surface px-4 py-2 text-caption font-bold text-warning-text">
                    {waited}분째 기다리고 있어요
                </p>
            )}
            <button
                type="button"
                onClick={onOpen}
                className="flex flex-col gap-2 text-left focus-visible:outline-2 focus-visible:outline-primary"
            >
                <span className="flex items-center justify-between gap-2">
                    <span className="flex items-center gap-2">
                        <OrderStatusBadge
                            status={order.status}
                            label={order.statusLabel}
                        />
                        {latest && (
                            <span
                                aria-hidden="true"
                                className="size-2 rounded-full bg-primary motion-safe:animate-[dot-pulse_1.2s_ease-in-out_infinite]"
                            />
                        )}
                    </span>
                    <span
                        className={`text-caption ${late ? "font-bold text-warning-text" : "text-text-secondary"}`}
                    >
                        {waited < 1 ? "방금 전" : `${waited}분 전`}
                    </span>
                </span>
                <span className="text-micro text-text-tertiary">
                    {order.orderNo}
                </span>
                <span className="text-label">{order.itemSummary}</span>
                <span className="text-subheading font-bold tabular-nums">
                    {formatPrice(order.totalAmount)}
                </span>
                <span className="text-caption text-text-secondary">
                    {order.address}
                </span>
                <span className="self-stretch rounded-sm bg-white px-3 py-1 text-caption text-text-button-secondary">
                    {order.requestMemo || "요청사항 없음"}
                </span>
                <span className="sr-only">상세 보기</span>
            </button>
            <div className="mt-1">
                <OrderActionButtons order={order} actions={actions} />
            </div>
        </article>
    );
}
