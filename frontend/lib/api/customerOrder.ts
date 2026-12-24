import { apiFetch } from "@/lib/api/client";
import type {
    Cart,
    CustomerOrder,
    CustomerOrderListItem,
    OrderCancelRequest,
    OrderCreated,
    OrderCreateRequest,
    OrderQuote,
} from "@/types/order";

/** 금액 미리보기. 저장하지 않고 로그인 없이 쓴다. */
export function quoteOrder(cart: Cart): Promise<OrderQuote> {
    return apiFetch<OrderQuote>(
        "/api/orders/quote",
        { method: "POST", body: JSON.stringify(cart) },
        { redirectOnUnauthorized: false },
    );
}

export function createOrder(
    request: OrderCreateRequest,
): Promise<OrderCreated> {
    return apiFetch<OrderCreated>("/api/orders", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

export function fetchMyOrders(): Promise<CustomerOrderListItem[]> {
    return apiFetch<CustomerOrderListItem[]>("/api/orders");
}

/** 탈퇴를 막는, 진행 중이거나 환불이 끝나지 않은 내 주문. */
export function fetchUnfinishedOrders(): Promise<CustomerOrderListItem[]> {
    return apiFetch<CustomerOrderListItem[]>("/api/orders?unfinished=true");
}

export function fetchMyOrder(orderNo: string): Promise<CustomerOrder> {
    return apiFetch<CustomerOrder>(
        `/api/orders/${encodeURIComponent(orderNo)}`,
    );
}

/** 가게가 수락하기 전의 내 주문을 취소한다. */
export function cancelOrder(
    orderNo: string,
    request: OrderCancelRequest,
): Promise<void> {
    return apiFetch<void>(`/api/orders/${encodeURIComponent(orderNo)}/cancel`, {
        method: "POST",
        body: JSON.stringify(request),
    });
}
