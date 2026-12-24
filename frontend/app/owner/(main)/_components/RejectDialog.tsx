"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { Spinner } from "@/components/common/Spinner";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useCodes } from "@/hooks/useCodes";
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
    const { run, pending } = useAsyncAction();
    const { codes: allCodes, loading } = useCodes("REJECT_REASON");
    const codes = allCodes.filter((code) => code.use);
    const [picked, setPicked] = useState<string | null>(null);
    const reasonCode = picked ?? codes[0]?.code;

    async function handleReject() {
        if (!reasonCode) {
            return;
        }
        try {
            const result = await run(() =>
                rejectOrder(order.orderId, reasonCode),
            );
            if (result) {
                onRejected(result);
            }
        } catch (err) {
            onFail(err);
        }
    }

    return (
        <Dialog
            open
            onClose={onClose}
            closeDisabled={pending}
            title="주문을 거절할까요?"
        >
            <p className="text-body-sm text-text-secondary">
                {order.orderNo} · {formatPrice(order.totalAmount)}
                <br />
                거절하면 손님에게 결제 금액이 자동으로 전액 환불돼요.
            </p>
            <fieldset className="flex flex-col" disabled={pending}>
                <legend className="mb-1 text-label font-medium text-text-secondary">
                    거절 사유 (손님에게 보여요)
                </legend>
                {loading && <Spinner label="거절 사유를 불러오는 중이에요" />}
                {!loading && codes.length === 0 && (
                    <p role="alert" className="text-body-sm text-danger-text">
                        거절 사유를 불러오지 못했어요. 닫고 다시 열어 주세요.
                    </p>
                )}
                {codes.map((code) => (
                    <label
                        key={code.code}
                        className="flex min-h-12 items-center gap-3 text-body"
                    >
                        <input
                            type="radio"
                            name="reject-reason"
                            value={code.code}
                            checked={code.code === reasonCode}
                            onChange={() => setPicked(code.code)}
                            className="size-5 accent-primary"
                        />
                        {code.codeName}
                    </label>
                ))}
            </fieldset>
            <div className="mt-2 grid grid-cols-2 gap-2">
                <Button
                    variant="secondary"
                    size="medium"
                    onClick={onClose}
                    disabled={pending}
                >
                    닫기
                </Button>
                <Button
                    variant="danger"
                    size="medium"
                    onClick={handleReject}
                    loading={pending}
                    disabled={!reasonCode}
                >
                    거절하고 환불하기
                </Button>
            </div>
        </Dialog>
    );
}
