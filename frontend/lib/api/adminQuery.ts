import { apiFetch } from "@/lib/api/client";
import { queryString } from "@/lib/api/queryString";
import type {
    LoginHistoryCounts,
    LoginHistoryItem,
    LoginResult,
    OrderAdminCounts,
    OrderAdminDetail,
    OrderAdminFilter,
    OrderListItem,
    PageResult,
    StoreAdminCounts,
    StoreAdminDetail,
    StoreAdminFilter,
    StoreAdminListItem,
} from "@/types/adminQuery";

export function fetchLoginHistories(params: {
    result?: LoginResult;
    q?: string;
    days?: number;
    page: number;
}): Promise<PageResult<LoginHistoryItem, LoginHistoryCounts>> {
    return apiFetch(`/api/admin/logins?${queryString(params)}`);
}

export function fetchAdminOrders(params: {
    status?: OrderAdminFilter;
    q?: string;
    days?: number;
    page: number;
}): Promise<PageResult<OrderListItem, OrderAdminCounts>> {
    return apiFetch(`/api/admin/orders?${queryString(params)}`);
}

export function fetchAdminOrder(orderId: number): Promise<OrderAdminDetail> {
    return apiFetch(`/api/admin/orders/${orderId}`);
}

export function fetchAdminStores(params: {
    status?: StoreAdminFilter;
    q?: string;
    page: number;
}): Promise<PageResult<StoreAdminListItem, StoreAdminCounts>> {
    return apiFetch(`/api/admin/stores?${queryString(params)}`);
}

export function fetchAdminStore(storeId: number): Promise<StoreAdminDetail> {
    return apiFetch(`/api/admin/stores/${storeId}`);
}
