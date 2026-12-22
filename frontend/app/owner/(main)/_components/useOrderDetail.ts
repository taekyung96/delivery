"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { ApiError, messageOf } from "@/lib/api/client";
import { fetchOrder } from "@/lib/api/order";
import type { OrderDetail } from "@/types/order";

interface DetailState {
    orderId: number;
    order: OrderDetail | null;
    error: string | null;
}

/**
 * 주문 상세를 불러온다. refreshKey가 바뀌면 다시 조회한다.
 *
 * @param orderId 열린 주문이 없으면 null. 숫자가 아닌 주소 값(NaN)은 "찾을 수 없어요"가 된다
 */
export function useOrderDetail(orderId: number | null, refreshKey: unknown) {
    const [state, setState] = useState<DetailState | null>(null);
    // 동작 결과를 넣은 뒤에 도착한 이전 조회 응답은 버린다
    const versionRef = useRef(0);
    const valid =
        orderId !== null && Number.isSafeInteger(orderId) && orderId > 0;

    useEffect(() => {
        if (!valid) {
            return;
        }
        let active = true;
        const version = ++versionRef.current;
        const current = () => active && version === versionRef.current;
        fetchOrder(orderId)
            .then((order) => {
                if (current()) {
                    setState({ orderId, order, error: null });
                }
            })
            .catch((err: unknown) => {
                if (!current()) {
                    return;
                }
                const missing =
                    err instanceof ApiError && err.code === "ORDER_NOT_FOUND";
                // 다시 조회가 실패해도 보이던 내용은 지우지 않는다
                setState((prev) =>
                    prev?.orderId === orderId && prev.order && !missing
                        ? prev
                        : {
                              orderId,
                              order: null,
                              error: messageOf(err, "주문을 불러오지 못했어요"),
                          },
                );
            });
        return () => {
            active = false;
        };
    }, [orderId, valid, refreshKey]);

    const apply = useCallback((order: OrderDetail) => {
        versionRef.current += 1;
        setState((prev) =>
            prev?.orderId === order.orderId
                ? { orderId: order.orderId, order, error: null }
                : prev,
        );
    }, []);

    const matched = state !== null && state.orderId === orderId ? state : null;
    return {
        order: matched?.order ?? null,
        error:
            orderId !== null && !valid
                ? "주문을 찾을 수 없어요"
                : (matched?.error ?? null),
        apply,
    };
}
