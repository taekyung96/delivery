import { Button } from "@/components/common/Button";
import { minutesBetween } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderSummary } from "@/types/order";
import { OrderActionButtons } from "./OrderActionButtons";
import type { OrderActions } from "./useOrderActions";

interface CookingOrderCardProps {
    order: OrderSummary;
    now: number;
    onOpen: () => void;
    actions: OrderActions;
}

/** 조리 중 주문 카드. 예상 시간 대비 진행 막대를 보여준다. */
export function CookingOrderCard({
    order,
    now,
    onOpen,
    actions,
}: CookingOrderCardProps) {
    const elapsed = minutesBetween(order.acceptedAt ?? order.paidAt, now);
    const expected = order.expectedCookMinutes ?? 0;
    const percent =
        expected > 0 ? Math.min(100, (elapsed / expected) * 100) : 0;
    const progressText =
        elapsed > expected
            ? `${elapsed}분 / 예상 ${expected}분 · ${elapsed - expected}분 지남`
            : `${elapsed}분 / 예상 ${expected}분`;
    return (
        <article className="flex flex-col gap-2 rounded-xl border border-border-default p-4">
            <div className="flex items-center justify-between gap-2">
                <span className="text-caption font-bold text-text-button-secondary">
                    조리 {elapsed}분째
                </span>
                <span className="text-micro text-text-tertiary">
                    {order.orderNo}
                </span>
            </div>
            <div className="flex flex-col gap-1">
                <div
                    role="progressbar"
                    aria-label="조리 진행"
                    aria-valuenow={Math.min(elapsed, expected)}
                    aria-valuemin={0}
                    aria-valuemax={expected}
                    aria-valuetext={progressText}
                    className="h-1.5 overflow-hidden rounded-full bg-bg-muted"
                >
                    <div
                        className="h-full rounded-full bg-primary"
                        style={{ width: `${percent}%` }}
                    />
                </div>
                <span className="text-micro tabular-nums text-text-tertiary">
                    {progressText}
                </span>
            </div>
            <span className="text-label">{order.itemSummary}</span>
            <span className="text-subheading font-bold tabular-nums">
                {formatPrice(order.totalAmount)}
            </span>
            <div className="mt-1 flex gap-2">
                <Button
                    variant="secondary"
                    size="medium"
                    className="flex-1"
                    onClick={onOpen}
                >
                    상세
                </Button>
                <div className="flex-1">
                    <OrderActionButtons order={order} actions={actions} />
                </div>
            </div>
        </article>
    );
}
