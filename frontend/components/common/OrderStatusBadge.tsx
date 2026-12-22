import type { OrderStatus } from "@/types/order";

/** 상태별 색. 주문 상태 색은 여기서만 정한다. */
const STATUS_CLASS: Record<OrderStatus, string> = {
    PAYMENT_PENDING: "bg-bg-muted text-text-secondary",
    PAID: "bg-primary text-text-on-primary",
    COOKING: "bg-primary-subtle text-primary",
    COMPLETED: "bg-success-surface text-success",
    FAILED: "bg-danger-surface text-danger-text",
    CANCELED: "bg-danger-surface text-danger-text",
};

interface OrderStatusBadgeProps {
    status: OrderStatus;
    /** 서버가 준 statusLabel. */
    label: string;
}

/** 주문 상태 배지. */
export function OrderStatusBadge({ status, label }: OrderStatusBadgeProps) {
    return (
        <span
            className={`inline-block shrink-0 whitespace-nowrap rounded-sm px-2 py-0.5 text-micro font-bold ${STATUS_CLASS[status]}`}
        >
            {label}
        </span>
    );
}
