import { apiFetch } from "@/lib/api/client";
import { queryString } from "@/lib/api/queryString";
import type {
    OrderHistoryFilter,
    OrderHistoryResult,
} from "@/types/adminQuery";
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

/** fetchOrderHistory와 같은 조건의 엑셀 경로. 모든 쪽을 담는다. */
export const orderHistoryFilePath = (params: {
    status?: OrderHistoryFilter;
    q?: string;
    from?: string;
    to?: string;
}) => `/api/owner/orders/history/file?${queryString(params)}`;

/** 끝난 주문 목록. 합계는 기간만 반영한다. */
export function fetchOrderHistory(params: {
    status?: OrderHistoryFilter;
    q?: string;
    from?: string;
    to?: string;
    page: number;
}): Promise<OrderHistoryResult> {
    return apiFetch<OrderHistoryResult>(
        `/api/owner/orders/history?${queryString(params)}`,
    );
}
