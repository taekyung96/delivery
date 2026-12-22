import { apiFetch } from "@/lib/api/client";
import type { OrderBoard, OrderDetail } from "@/types/order";

/** 주문 알림 SSE 주소. EventSource는 같은 출처의 쿠키를 그대로 보낸다. */
export const ORDER_STREAM_PATH = "/api/owner/orders/stream";

export function fetchOrderBoard(): Promise<OrderBoard> {
    return apiFetch<OrderBoard>("/api/owner/orders");
}

export function fetchOrder(orderId: number): Promise<OrderDetail> {
    return apiFetch<OrderDetail>(`/api/owner/orders/${orderId}`);
}

export function acceptOrder(
    orderId: number,
    cookMinutes: number,
): Promise<OrderDetail> {
    return apiFetch<OrderDetail>(`/api/owner/orders/${orderId}/accept`, {
        method: "POST",
        body: JSON.stringify({ cookMinutes }),
    });
}

export function rejectOrder(
    orderId: number,
    reasonCode: string,
): Promise<OrderDetail> {
    return apiFetch<OrderDetail>(`/api/owner/orders/${orderId}/reject`, {
        method: "POST",
        body: JSON.stringify({ reasonCode }),
    });
}

export function completeOrder(orderId: number): Promise<OrderDetail> {
    return apiFetch<OrderDetail>(`/api/owner/orders/${orderId}/complete`, {
        method: "POST",
    });
}

export function createTestOrder(): Promise<OrderDetail> {
    return apiFetch<OrderDetail>("/api/owner/orders/test", { method: "POST" });
}
