"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Chip } from "@/components/common/Chip";
import { Dialog } from "@/components/common/Dialog";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useNow } from "@/hooks/useNow";
import { acceptOrder } from "@/lib/api/order";
import { formatKoreanTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderDetail, OrderSummary } from "@/types/order";

const COOK_MINUTES = [10, 20, 30, 40, 50, 60];

interface AcceptDialogProps {
    order: OrderSummary;
    defaultCookMinutes: number;
    onClose: () => void;
    onAccepted: (order: OrderDetail) => void;
    onFail: (err: unknown) => void;
}

/** 조리 예상 시간을 골라 주문을 수락하는 대화상자. 열 때마다 새로 마운트한다. */
export function AcceptDialog({
    order,
    defaultCookMinutes,
    onClose,
    onAccepted,
    onFail,
}: AcceptDialogProps) {
    const { run, pending } = useAsyncAction();
    const now = useNow();
    // 고르기 전에는 기본값을 따른다(보드를 늦게 받아도 반영된다)
    const [picked, setPicked] = useState<number | null>(null);
    const minutes = picked ?? defaultCookMinutes;

    async function handleAccept() {
        try {
            const result = await run(() => acceptOrder(order.orderId, minutes));
            if (result) {
                onAccepted(result);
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
            title="주문을 수락할까요?"
        >
            <p className="text-body-sm text-text-secondary">
                {order.orderNo} · {formatPrice(order.totalAmount)}
                <br />
                {order.itemSummary}
            </p>
            <div className="flex flex-col gap-2">
                <p className="text-label font-medium text-text-secondary">
                    조리 예상 시간 (손님에게 보여요)
                </p>
                <div
                    role="radiogroup"
                    aria-label="조리 예상 시간"
                    className="grid grid-cols-3 gap-2"
                >
                    {COOK_MINUTES.map((value) => (
                        <Chip
                            key={value}
                            shape="block"
                            selected={value === minutes}
                            onSelect={() => setPicked(value)}
                        >
                            {value}분
                        </Chip>
                    ))}
                </div>
            </div>
            <p className="rounded-md bg-bg-subtle px-4 py-3 text-label text-text-secondary">
                조리 완료 예상{" "}
                <strong className="tabular-nums text-text-primary">
                    {formatKoreanTime(now + minutes * 60_000)}
                </strong>
                <br />
                <span className="text-caption text-text-tertiary">
                    지난번에 고른 시간이 먼저 선택돼요
                </span>
            </p>
            <div className="mt-2 grid grid-cols-[1fr_2fr] gap-2">
                <Button
                    variant="secondary"
                    size="medium"
                    onClick={onClose}
                    disabled={pending}
                >
                    닫기
                </Button>
                <Button size="medium" onClick={handleAccept} loading={pending}>
                    {minutes}분으로 수락하기
                </Button>
            </div>
        </Dialog>
    );
}
