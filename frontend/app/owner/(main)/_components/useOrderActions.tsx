"use client";

import { useLayoutEffect, useState } from "react";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError, messageOf } from "@/lib/api/client";
import { completeOrder } from "@/lib/api/order";
import type { OrderDetail, OrderSummary } from "@/types/order";
import { AcceptDialog } from "./AcceptDialog";
import { RejectDialog } from "./RejectDialog";

export interface OrderActions {
    accept: (order: OrderSummary) => void;
    reject: (order: OrderSummary) => void;
    complete: (order: OrderSummary) => void;
    /** 조리 완료를 처리 중인 주문. 없으면 null. */
    completingId: number | null;
}

interface UseOrderActionsOptions {
    defaultCookMinutes: number;
    onChanged: (order: OrderDetail) => void;
    /** 그사이 다른 곳에서 처리된 주문이면 다시 조회한다. */
    onStale: () => void;
    /** 거절·조리 완료로 주문이 끝났다. 열려 있던 상세를 닫는다. */
    onFinished: (orderId: number) => void;
}

/**
 * 수락·거절·조리 완료 동작과 대화상자. 서버가 확인한 뒤에만 화면을 바꾼다.
 */
export function useOrderActions({
    defaultCookMinutes,
    onChanged,
    onStale,
    onFinished,
}: UseOrderActionsOptions) {
    const { showToast } = useToast();
    const { run } = useAsyncAction();
    const [completingId, setCompletingId] = useState<number | null>(null);
    const [target, setTarget] = useState<{
        type: "accept" | "reject";
        order: OrderSummary;
    } | null>(null);

    // 화면을 떠나면(Activity 숨김) 대화상자를 닫는다
    useLayoutEffect(() => () => setTarget(null), []);

    function succeed(order: OrderDetail, message: string) {
        setTarget(null);
        onChanged(order);
        showToast({ variant: "success", message });
    }

    function fail(err: unknown) {
        showToast({
            variant: "error",
            message: messageOf(err, "처리하지 못했어요"),
        });
        if (err instanceof ApiError && err.code === "ORDER_ALREADY_CHANGED") {
            setTarget(null);
            onStale();
        }
    }

    const actions: OrderActions = {
        accept: (order) => setTarget({ type: "accept", order }),
        reject: (order) => setTarget({ type: "reject", order }),
        complete: (order) =>
            void run(async () => {
                setCompletingId(order.orderId);
                try {
                    succeed(
                        await completeOrder(order.orderId),
                        "조리 완료 처리했어요",
                    );
                    onFinished(order.orderId);
                } catch (err) {
                    fail(err);
                } finally {
                    setCompletingId(null);
                }
            }),
        completingId,
    };

    const dialogs = (
        <>
            {target?.type === "accept" && (
                <AcceptDialog
                    order={target.order}
                    defaultCookMinutes={defaultCookMinutes}
                    onClose={() => setTarget(null)}
                    onAccepted={(order) => succeed(order, "주문을 수락했어요")}
                    onFail={fail}
                />
            )}
            {target?.type === "reject" && (
                <RejectDialog
                    order={target.order}
                    onClose={() => setTarget(null)}
                    onRejected={(order) => {
                        succeed(order, "주문을 거절했어요");
                        onFinished(order.orderId);
                    }}
                    onFail={fail}
                />
            )}
        </>
    );

    return { actions, dialogs };
}
