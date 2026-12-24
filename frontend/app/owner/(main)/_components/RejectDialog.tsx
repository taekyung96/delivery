"use client";

import { ReasonDialog } from "@/components/common/ReasonDialog";
import { rejectOrder } from "@/lib/api/order";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderDetail, OrderSummary } from "@/types/order";

interface RejectDialogProps {
    order: OrderSummary;
    onClose: () => void;
    onRejected: (order: OrderDetail) => void;
    onFail: (err: unknown) => void;
}

/** 거절 사유를 골라 주문을 거절하는 대화상자. 열 때마다 새로 마운트한다. */
export function RejectDialog({
    order,
    onClose,
    onRejected,
    onFail,
}: RejectDialogProps) {
    return (
        <ReasonDialog
            title="주문을 거절할까요?"
            description={
                <>
                    {order.orderNo} · {formatPrice(order.totalAmount)}
                    <br />
                    거절하면 손님에게 결제 금액이 자동으로 전액 환불돼요.
                </>
            }
            codeGroup="REJECT_REASON"
            reasonName="거절 사유"
            legend="거절 사유 (손님에게 보여요)"
            confirmLabel="거절하고 환불하기"
            onClose={onClose}
            onConfirm={async (reasonCode) =>
                onRejected(await rejectOrder(order.orderId, reasonCode))
            }
            onFail={onFail}
        />
    );
}
