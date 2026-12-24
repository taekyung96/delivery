import { apiFetch } from "@/lib/api/client";
import type { MenuBoard } from "@/types/menu";
import type { CustomerStore } from "@/types/store";

// 로그인 없이 보는 API라 401이어도 로그인 화면으로 보내지 않는다
const PUBLIC = { redirectOnUnauthorized: false };

/** 가게 전체. 영업 중인 가게가 먼저 온다. */
export function fetchStores(): Promise<CustomerStore[]> {
    return apiFetch<CustomerStore[]>("/api/stores", undefined, PUBLIC);
}

export function fetchStore(storeId: number): Promise<CustomerStore> {
    return apiFetch<CustomerStore>(`/api/stores/${storeId}`, undefined, PUBLIC);
}

export function fetchStoreMenus(storeId: number): Promise<MenuBoard> {
    return apiFetch<MenuBoard>(
        `/api/stores/${storeId}/menus`,
        undefined,
        PUBLIC,
    );
}
