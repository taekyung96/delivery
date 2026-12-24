"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { useCart } from "@/hooks/useCart";
import { useCartQuote } from "@/hooks/useCartQuote";
import { CheckoutForm } from "./CheckoutForm";

/** 장바구니와 금액을 확인한 뒤 주문서를 보여 준다. */
export function CheckoutView() {
    const router = useRouter();
    const { cart, ready } = useCart();
    const { quote, lastQuote, error, reload } = useCartQuote(cart);
    // 빈 장바구니거나 주문할 수 없는 상태면 이유를 볼 수 있는 장바구니로 보낸다
    const blocked = (ready && !cart) || quote?.orderable === false;

    useEffect(() => {
        if (blocked) {
            router.replace("/cart");
        }
    }, [blocked, router]);

    if (error && !lastQuote) {
        return <LoadError onRetry={reload} />;
    }
    if (!cart || !lastQuote) {
        return <PageLoading message="주문서를 준비하는 중이에요" />;
    }
    return (
        <CheckoutForm
            cart={cart}
            quote={lastQuote}
            fresh={quote !== null}
            reload={reload}
        />
    );
}
