"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/common/Button";
import { LoginSheet } from "@/components/common/LoginSheet";
import { useAuth } from "@/hooks/useAuth";
import { clearLoginReturn, saveLoginReturn } from "@/lib/utils/loginReturn";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderQuote } from "@/types/order";

/** 주문할 수 없는 이유 또는 "N원 주문하기". */
function labelOf(quote: OrderQuote): string {
    if (quote.items.some((item) => item.unavailableReason)) {
        return "주문할 수 없는 메뉴를 삭제해 주세요";
    }
    if (!quote.store.open) {
        return "지금은 주문을 받지 않는 가게예요";
    }
    if (quote.shortageAmount > 0) {
        return `${formatPrice(quote.shortageAmount)} 더 담아 주세요`;
    }
    return `${formatPrice(quote.totalAmount)} 주문하기`;
}

/** 주문서로 가는 버튼. 손님으로 로그인하지 않았으면 로그인 창을 연다. */
export function CartOrderButton({ quote }: { quote: OrderQuote | null }) {
    const router = useRouter();
    const { user, loading } = useAuth();
    const [loginOpen, setLoginOpen] = useState(false);

    function handleOrder() {
        if (user?.userRole === "CUSTOMER") {
            router.push("/checkout");
            return;
        }
        saveLoginReturn("/checkout");
        setLoginOpen(true);
    }

    return (
        <>
            <Button
                className="w-full"
                disabled={!quote?.orderable || loading}
                onClick={handleOrder}
            >
                {quote ? labelOf(quote) : "주문하기"}
            </Button>
            <LoginSheet
                open={loginOpen}
                onClose={() => {
                    clearLoginReturn();
                    setLoginOpen(false);
                }}
            />
        </>
    );
}
