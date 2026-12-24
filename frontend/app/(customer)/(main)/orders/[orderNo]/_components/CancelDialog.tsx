"use client";

import { ReasonDialog } from "@/components/common/ReasonDialog";
import { cancelOrder } from "@/lib/api/customerOrder";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { CustomerOrder } from "@/types/order";

interface CancelDialogProps {
    order: CustomerOrder;
    onClose: () => void;
    onCanceled: () => void;
    onFail: (err: unknown) => void;
}

/** 취소 사유를 골라 내 주문을 취소하는 대화상자. 열 때마다 새로 마운트한다. */
export function CancelDialog({
    order,
    onClose,
    onCanceled,
    onFail,
}: CancelDialogProps) {
    return (
        <ReasonDialog
            title="주문을 취소할까요?"
            description={
                <>
                    가게가 주문을 수락하기 전이라 취소할 수 있어요.
                    {order.paymentMethod &&
                        ` 결제한 ${formatPrice(order.totalAmount)}은 전액 환불돼요.`}
                </>
            }
            codeGroup="CANCEL_REASON"
            reasonName="취소 사유"
            legend="취소 사유"
            confirmLabel="주문 취소하기"
            memoField={{
                code: "ETC",
                label: "기타 사유",
                placeholder: "취소 사유를 직접 적어 주세요",
                maxLength: 100,
            }}
            onClose={onClose}
            onConfirm={async (reasonCode, memo) => {
                await cancelOrder(order.orderNo, { reasonCode, memo });
                onCanceled();
            }}
            onFail={onFail}
        />
    );
}
