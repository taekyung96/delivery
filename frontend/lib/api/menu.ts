import { apiFetch } from "@/lib/api/client";
import type {
    MenuCategory,
    MenuItem,
    MenuOption,
    MenuOrderGroup,
    MenuSaveRequest,
} from "@/types/menu";

/**
 * 로그인한 사장님 가게의 메뉴 목록을 가져온다(화면 순서, 삭제된 메뉴 제외).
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

/** 옵션 선택지의 품절 여부를 전환한다. 누르는 즉시 반영된다. */
export function changeMenuOptionSoldOut(
    menuOptionId: number,
    soldOut: boolean,
): Promise<MenuOption> {
    return apiFetch<MenuOption>(
        `/api/owner/menus/options/${menuOptionId}/sold-out`,
        { method: "PATCH", body: JSON.stringify({ soldOut }) },
    );
}

/** 대표 메뉴 표시를 전환한다. 누르는 즉시 반영된다. */
export function changeMenuSignature(
    menuId: number,
    signature: boolean,
): Promise<MenuItem> {
    return apiFetch<MenuItem>(`/api/owner/menus/${menuId}/signature`, {
        method: "PATCH",
        body: JSON.stringify({ signature }),
    });
}

/**
 * 메뉴 사진을 올려 바로 교체한다. 새 메뉴는 저장해 menuId가 생긴 뒤에 부른다 (D4).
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

/** 메뉴 전체 배치(카테고리·순서)를 저장한다. */
export function saveMenuOrder(groups: MenuOrderGroup[]): Promise<MenuItem[]> {
    return apiFetch<MenuItem[]>("/api/owner/menus/order", {
        method: "PUT",
        body: JSON.stringify({ groups }),
    });
}

/** 메뉴와 카테고리를 함께 가져온다. */
export function fetchMenuBoard(): Promise<[MenuItem[], MenuCategory[]]> {
    return Promise.all([
        fetchMyMenus(),
        apiFetch<MenuCategory[]>("/api/owner/menu-categories"),
    ]);
}

export function createMenuCategory(
    menuCategoryName: string,
): Promise<MenuCategory> {
    return apiFetch<MenuCategory>("/api/owner/menu-categories", {
        method: "POST",
        body: JSON.stringify({ menuCategoryName }),
    });
}

export function renameMenuCategory(
    menuCategoryId: number,
    menuCategoryName: string,
): Promise<MenuCategory> {
    return apiFetch<MenuCategory>(
        `/api/owner/menu-categories/${menuCategoryId}`,
        { method: "PUT", body: JSON.stringify({ menuCategoryName }) },
    );
}

export function deleteMenuCategory(menuCategoryId: number): Promise<void> {
    return apiFetch<void>(`/api/owner/menu-categories/${menuCategoryId}`, {
        method: "DELETE",
    });
}

/** 카테고리 전체 순서를 저장한다. */
export function saveMenuCategoryOrder(
    menuCategoryIds: number[],
): Promise<MenuCategory[]> {
    return apiFetch<MenuCategory[]>("/api/owner/menu-categories/order", {
        method: "PUT",
        body: JSON.stringify({ menuCategoryIds }),
    });
}
