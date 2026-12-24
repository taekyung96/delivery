import { Badge } from "@/components/common/Badge";
import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
import type { OrderStatus } from "@/types/order";

/** 주문 상태 배지. 테스트 주문이면 "테스트", 환불에 실패했으면 "환불 실패" 배지를 덧붙인다. */
export function OrderBadges({
    status,
    statusLabel,
    testOrder,
    refundFailed = false,
}: {
    status: OrderStatus;
    statusLabel: string;
    testOrder: boolean;
    refundFailed?: boolean;
}) {
    return (
        <span className="inline-flex shrink-0 items-center gap-1">
            <OrderStatusBadge status={status} label={statusLabel} />
            {testOrder && <Badge variant="neutral">테스트</Badge>}
            {refundFailed && <Badge variant="warning">환불 실패</Badge>}
        </span>
    );
}
