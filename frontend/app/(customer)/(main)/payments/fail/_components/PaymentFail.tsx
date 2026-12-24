"use client";

import { useState } from "react";
import { useCart } from "@/hooks/useCart";
import { useCartQuote } from "@/hooks/useCartQuote";
import { FailedScreen } from "../../_components/FailedScreen";

/** 주소의 문구는 누구나 바꿀 수 있어 쓰지 않고, 오류 코드로 우리 문구를 고른다. */
const REASONS: Record<string, string> = {
    PAY_PROCESS_CANCELED: "결제를 취소했어요",
    PAY_PROCESS_ABORTED: "결제가 중간에 멈췄어요. 다시 결제해 주세요",
    REJECT_CARD_COMPANY:
        "카드사에서 결제를 거절했어요. 다른 카드로 결제해 주세요",
};

export function PaymentFail() {
    const [code] = useState(
        () => new URLSearchParams(window.location.search).get("code") ?? "",
    );
    const { cart } = useCart();
    const { quote } = useCartQuote(cart);

    return (
        <FailedScreen
            reason={
                Object.hasOwn(REASONS, code)
                    ? REASONS[code]
                    : "결제를 마치지 못했어요. 다시 결제해 주세요"
            }
            storeName={quote?.store.storeName}
            totalAmount={quote?.totalAmount}
        />
    );
}
