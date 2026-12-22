import { formatHourMinute } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderSummary } from "@/types/order";

interface DoneOrderRowProps {
    order: OrderSummary;
    onOpen: () => void;
}

/** 끝난 주문 한 줄. 누르면 상세를 연다. */
export function DoneOrderRow({ order, onOpen }: DoneOrderRowProps) {
    return (
        <button
            type="button"
            onClick={onOpen}
            className="flex flex-col gap-0.5 rounded-md border border-border-default px-4 py-3 text-left focus-visible:outline-2 focus-visible:outline-primary"
        >
            <span className="flex justify-between gap-2 text-label">
                <span className="font-medium">{order.itemSummary}</span>
                <span className="tabular-nums text-text-tertiary">
                    {order.finishedAt && formatHourMinute(order.finishedAt)}
                </span>
            </span>
            <span className="text-caption text-text-secondary">
                {formatPrice(order.totalAmount)} · {order.statusLabel}
            </span>
        </button>
    );
}
