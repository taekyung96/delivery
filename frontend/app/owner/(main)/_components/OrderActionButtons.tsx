import { Button, type ButtonSize } from "@/components/common/Button";
import type { OrderSummary } from "@/types/order";
import type { OrderActions } from "./useOrderActions";

interface OrderActionButtonsProps {
    order: OrderSummary;
    actions: OrderActions;
    size?: ButtonSize;
}

/** 주문 상태에 맞는 동작 버튼: 신규는 거절·수락, 조리 중은 조리 완료, 끝난 주문은 없음. */
export function OrderActionButtons({
    order,
    actions,
    size = "medium",
}: OrderActionButtonsProps) {
    if (order.status === "PAID") {
        return (
            <div className="grid grid-cols-2 gap-2">
                <Button
                    variant="outline"
                    size={size}
                    onClick={() => actions.reject(order)}
                >
                    거절
                </Button>
                <Button size={size} onClick={() => actions.accept(order)}>
                    수락
                </Button>
            </div>
        );
    }
    if (order.status === "COOKING") {
        return (
            <Button
                size={size}
                className="w-full whitespace-nowrap"
                loading={actions.completingId === order.orderId}
                disabled={actions.completingId !== null}
                onClick={() => actions.complete(order)}
            >
                조리 완료
            </Button>
        );
    }
    return null;
}
