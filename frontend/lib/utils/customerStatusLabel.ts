import type { CustomerOrderListItem } from "@/types/order";

/** 손님에게 보여 주는 주문 상태. 코드의 PAID 이름은 사장님 기준(새 주문)이라 바꾼다. */
export function customerStatusLabel(order: CustomerOrderListItem): string {
    if (order.refundStatus === "PENDING") {
        return "환불 처리 중";
    }
    return order.status === "PAID" ? "주문 확인 중" : order.statusLabel;
}
