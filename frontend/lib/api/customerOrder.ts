import { apiFetch } from "@/lib/api/client";
import type { OrderListItem } from "@/types/adminQuery";
import type {
    Cart,
    CustomerOrder,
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

export function fetchMyOrders(): Promise<OrderListItem[]> {
    return apiFetch<OrderListItem[]>("/api/orders");
}

export function fetchMyOrder(orderNo: string): Promise<CustomerOrder> {
    return apiFetch<CustomerOrder>(
        `/api/orders/${encodeURIComponent(orderNo)}`,
    );
}
