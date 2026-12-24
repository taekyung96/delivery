import { apiFetch } from "@/lib/api/client";
import type { PaymentConfirmRequest, PaymentResult } from "@/types/payment";

/** 결제 승인. 같은 요청을 다시 보내면 서버가 상태만 확인해 돌려준다. */
export function confirmPayment(
    request: PaymentConfirmRequest,
): Promise<PaymentResult> {
    return apiFetch<PaymentResult>("/api/payments/confirm", {
        method: "POST",
        body: JSON.stringify(request),
    });
}
