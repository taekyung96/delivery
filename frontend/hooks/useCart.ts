"use client";

import { useEffect, useMemo, useSyncExternalStore } from "react";
import {
    parseCart,
    readRawCart,
    subscribeCart,
    writeCart,
} from "@/lib/utils/cart";
import type { Cart } from "@/types/order";

/**
 * 저장된 장바구니. 다른 탭에서 바꿔도 따라간다.
 * @returns ready는 브라우저 저장값을 읽기 전이면 false
 */
export function useCart(): {
    cart: Cart | null;
    ready: boolean;
    count: number;
} {
    const raw = useSyncExternalStore(
        subscribeCart,
        readRawCart,
        () => undefined,
    );
    const cart = useMemo(() => parseCart(raw ?? null), [raw]);

    // 깨진 저장값은 비운다
    useEffect(() => {
        if (raw && !cart) {
            writeCart(null);
        }
    }, [raw, cart]);

    return {
        cart,
        ready: raw !== undefined,
        count: cart?.items.reduce((sum, item) => sum + item.quantity, 0) ?? 0,
    };
}
