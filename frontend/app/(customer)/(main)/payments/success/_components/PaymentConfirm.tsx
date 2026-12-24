"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError } from "@/lib/api/client";
import { confirmPayment } from "@/lib/api/payment";
import { writeCart } from "@/lib/utils/cart";
import type { PaymentConfirmRequest, PaymentResult } from "@/types/payment";
import { FailedScreen } from "../../_components/FailedScreen";
import { clearCheckoutForm } from "../../../checkout/_components/deliveryInput";
import { ApprovingScreen, PendingScreen, SuccessScreen } from "./ResultViews";

type State =
    | { kind: "approving" }
    | { kind: "result"; result: PaymentResult }
    | { kind: "unknown" }
    | { kind: "rejected"; message: string };

/** 서버 승인 API를 부르고 서버가 준 status로만 결과를 정한다. */
export function PaymentConfirm({
    request,
}: {
    request: PaymentConfirmRequest;
}) {
    const [state, setState] = useState<State>({ kind: "approving" });
    const { run, pending } = useAsyncAction();
    const started = useRef(false);

    const confirm = useCallback(async () => {
        try {
            const result = await run(() => confirmPayment(request));
            if (!result) {
                return;
            }
            if (result.status === "DONE") {
                writeCart(null);
                clearCheckoutForm();
            }
            // 최종 상태가 된 뒤에만 결제 키를 지운다. 그전에는 새로고침으로 다시 확인할 수 있어야 한다
            if (result.status !== "CONFIRMING") {
                window.history.replaceState(
                    null,
                    "",
                    `${window.location.pathname}?orderId=${encodeURIComponent(request.orderNo)}`,
                );
            }
            setState({ kind: "result", result });
        } catch (err) {
            // 금액 불일치는 승인을 시도하지 않은 것이 확실하다. 그 밖의 오류는 실패로 단정하지 않는다
            setState(
                err instanceof ApiError &&
                    err.code === "PAYMENT_AMOUNT_MISMATCH"
                    ? { kind: "rejected", message: err.message }
                    : { kind: "unknown" },
            );
        }
    }, [request, run]);

    useEffect(() => {
        if (!started.current) {
            started.current = true;
            confirm();
        }
    }, [confirm]);

    if (state.kind === "approving") {
        return <ApprovingScreen attempt={request} />;
    }
    if (state.kind === "rejected") {
        return <FailedScreen reason={state.message} />;
    }
    const result = state.kind === "result" ? state.result : null;
    if (result?.status === "DONE") {
        return <SuccessScreen result={result} />;
    }
    if (result?.status === "FAILED") {
        return (
            <FailedScreen
                reason={result.failureMessage}
                storeName={result.storeName}
                totalAmount={result.totalAmount}
            />
        );
    }
    if (result && result.status !== "CONFIRMING") {
        return (
            <FailedScreen
                canceled
                storeName={result.storeName}
                totalAmount={result.totalAmount}
            />
        );
    }
    return (
        <PendingScreen
            attempt={request}
            result={result}
            checking={pending}
            onRetry={confirm}
        />
    );
}
