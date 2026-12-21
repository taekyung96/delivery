import { apiFetch } from "@/lib/api/client";
import type { MenuItem, MenuSaveRequest } from "@/types/menu";

/**
 * 로그인한 사장님 가게의 메뉴 목록을 가져온다(등록순, 삭제된 메뉴 제외).
 */
export function fetchMyMenus(): Promise<MenuItem[]> {
    return apiFetch<MenuItem[]>("/api/owner/menus");
}

/**
 * 메뉴를 추가한다.
 */
export function createMenu(request: MenuSaveRequest): Promise<MenuItem> {
    return apiFetch<MenuItem>("/api/owner/menus", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/**
 * 메뉴 정보(이름·설명·가격)를 수정한다.
 */
export function updateMenu(
    menuId: number,
    request: MenuSaveRequest,
): Promise<MenuItem> {
    return apiFetch<MenuItem>(`/api/owner/menus/${menuId}`, {
        method: "PUT",
        body: JSON.stringify(request),
    });
}

/**
 * 품절 여부를 전환한다. 저장 버튼과 무관하게 누르는 즉시 반영된다 (D3).
 */
export function changeMenuSoldOut(
    menuId: number,
    soldOut: boolean,
): Promise<MenuItem> {
    return apiFetch<MenuItem>(`/api/owner/menus/${menuId}/sold-out`, {
        method: "PATCH",
        body: JSON.stringify({ soldOut }),
    });
}

/**
 * 메뉴 사진을 올려 바로 교체한다. 새 메뉴는 먼저 저장해 menuId가 생긴 뒤에만 올릴 수 있다 (D4).
 */
export function uploadMenuImage(menuId: number, file: File): Promise<MenuItem> {
    const formData = new FormData();
    formData.append("file", file);
    return apiFetch<MenuItem>(`/api/owner/menus/${menuId}/image`, {
        method: "PUT",
        body: formData,
    });
}

/**
 * 메뉴를 삭제한다(숨김 처리 — 주문 내역은 그대로 남는다, D5).
 */
export function deleteMenu(menuId: number): Promise<void> {
    return apiFetch<void>(`/api/owner/menus/${menuId}`, { method: "DELETE" });
}
