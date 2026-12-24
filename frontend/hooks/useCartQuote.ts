"use client";

import { useToast } from "@/components/common/Toast";
import { useLoad } from "@/hooks/useLoad";
import { ApiError } from "@/lib/api/client";
import { quoteOrder } from "@/lib/api/customerOrder";
import { lineKey, readCart, writeCart } from "@/lib/utils/cart";
import type { Cart, OrderQuote, OrderQuoteItem } from "@/types/order";

/** 줄의 금액 정보와 그때 요청한 수량. */
export interface QuotedLine extends OrderQuoteItem {
    key: string;
}

/**
 * 장바구니 금액 미리보기. 장바구니가 바뀌면 다시 부르고 늦게 온 이전 응답은 버린다. 비어 있으면 부르지 않는다.
 * @returns quote는 지금 장바구니에 대한 응답(기다리는 중이면 null), lines는 마지막으로 받은 줄 정보
 */
export function useCartQuote(cart: Cart | null) {
    const key = cart ? JSON.stringify(cart) : "";
    const { showToast } = useToast();
    const { data, error, reload } = useLoad<{
        key: string;
        quote: OrderQuote;
        lines: Map<string, QuotedLine>;
    } | null>(
        key,
        async () => {
            if (!cart) {
                return null;
            }
            const quote = await quoteOrder(cart).catch((err: unknown) => {
                // 가게가 없어졌거나 정지되면 이 장바구니로는 주문할 수 없어 비운다
                if (
                    err instanceof ApiError &&
                    err.code === "NOT_FOUND" &&
                    readCart()?.storeId === cart.storeId
                ) {
                    writeCart(null);
                    showToast({
                        variant: "error",
                        message:
                            "지금은 주문할 수 없는 가게라 장바구니를 비웠어요",
                    });
                }
                throw err;
            });
            return {
                key,
                quote,
                lines: new Map(
                    quote.items.map((item, index) => {
                        const line = lineKey(cart.items[index]);
                        return [line, { ...item, key: line }];
                    }),
                ),
            };
        },
        "금액을 확인하지 못했어요",
    );

    return {
        quote: cart && data?.key === key ? data.quote : null,
        /** 지난 응답을 포함한 마지막 값. 화면이 깜빡이지 않게 쓴다. */
        lastQuote: cart ? (data?.quote ?? null) : null,
        lines: data?.lines,
        error: cart ? error : null,
        reload,
    };
}
