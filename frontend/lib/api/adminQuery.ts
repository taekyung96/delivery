import { apiFetch } from "@/lib/api/client";
import { queryString } from "@/lib/api/queryString";
import type {
    AuditCounts,
    AuditItem,
    AuditType,
    SystemSetting,
    SystemSettingKey,
    LoginHistoryCounts,
    LoginHistoryItem,
    LoginResult,
    OrderAdminCounts,
    OrderAdminDetail,
    OrderAdminFilter,
    OrderAdminListItem,
    PageResult,
    StoreAdminCounts,
    StoreAdminDetail,
    StoreAdminFilter,
    StoreAdminListItem,
} from "@/types/adminQuery";

export function fetchLoginHistories(params: {
    result?: LoginResult;
    q?: string;
    from?: string;
    to?: string;
    page: number;
}): Promise<PageResult<LoginHistoryItem, LoginHistoryCounts>> {
    return apiFetch(`/api/admin/logins?${queryString(params)}`);
}

export function fetchAdminOrders(params: {
    status?: OrderAdminFilter;
    q?: string;
    from?: string;
    to?: string;
    page: number;
}): Promise<PageResult<OrderAdminListItem, OrderAdminCounts>> {
    return apiFetch(`/api/admin/orders?${queryString(params)}`);
}

/** fetchAdminOrders와 같은 조건의 엑셀 경로. 모든 쪽을 담는다. */
export const adminOrdersFilePath = (params: {
    status?: OrderAdminFilter;
    q?: string;
    from?: string;
    to?: string;
}) => `/api/admin/orders/file?${queryString(params)}`;

export function fetchAdminOrder(orderId: number): Promise<OrderAdminDetail> {
    return apiFetch(`/api/admin/orders/${orderId}`);
}

/** 환불을 바로 다시 요청한다. refunded가 false면 아직 환불되지 않았다. */
export function retryRefund(orderId: number): Promise<{ refunded: boolean }> {
    return apiFetch(`/api/admin/orders/${orderId}/refund/retry`, {
        method: "POST",
    });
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

export function fetchAudits(params: {
    type?: AuditType;
    q?: string;
    from?: string;
    to?: string;
    page: number;
}): Promise<PageResult<AuditItem, AuditCounts>> {
    return apiFetch(`/api/admin/audits?${queryString(params)}`);
}

export function fetchSystemSettings(): Promise<SystemSetting[]> {
    return apiFetch("/api/admin/settings");
}

export function changeSystemSetting(
    key: SystemSettingKey,
    value: string,
): Promise<SystemSetting> {
    return apiFetch(`/api/admin/settings/${key}`, {
        method: "PUT",
        body: JSON.stringify({ value }),
    });
}
