import type { MenuCategory, MenuItem, MenuOrderGroup } from "@/types/menu";

/** 끌어서 순서를 바꾸는 묶음. key가 null이면 "분류 없음"(또는 묶음이 하나뿐인 목록). */
export interface SortGroup<T = number> {
    key: number | null;
    /** 비어 있으면 제목을 그리지 않는다. */
    name: string;
    ids: T[];
}

/**
 * 메뉴를 카테고리 순서대로 묶는다. "분류 없음"은 맨 뒤이며, 메뉴가 있을 때만 보인다.
 * 카테고리가 하나도 없으면 제목 없는 묶음 하나다. 메뉴 배열의 순서가 묶음 안 순서다.
 */
export function groupMenus(
    menus: MenuItem[],
    categories: MenuCategory[],
): SortGroup[] {
    const known = new Set(categories.map((c) => c.menuCategoryId));
    const groups: SortGroup[] = categories.map((category) => ({
        key: category.menuCategoryId,
        name: category.menuCategoryName,
        ids: menus
            .filter((m) => m.menuCategoryId === category.menuCategoryId)
            .map((m) => m.menuId),
    }));
    const rest = menus
        .filter(
            (m) => m.menuCategoryId === null || !known.has(m.menuCategoryId),
        )
        .map((m) => m.menuId);
    if (rest.length > 0) {
        groups.push({
            key: null,
            name: categories.length > 0 ? "분류 없음" : "",
            ids: rest,
        });
    }
    return groups;
}

/** id를 toKey 묶음의 index 자리로 옮긴다. index는 옮기는 항목을 뺀 목록 기준이다. */
export function moveItem(
    groups: SortGroup[],
    id: number,
    toKey: number | null,
    index: number,
): SortGroup[] {
    return groups.map((group) => {
        const ids = group.ids.filter((other) => other !== id);
        if (group.key === toKey) {
            ids.splice(index, 0, id);
        }
        return { ...group, ids };
    });
}

/** 서버에 보내는 배치. 빈 묶음은 뺀다. */
export function layoutOf(groups: SortGroup[]): MenuOrderGroup[] {
    return groups
        .filter((group) => group.ids.length > 0)
        .map((group) => ({ menuCategoryId: group.key, menuIds: group.ids }));
}

/** 배치대로 카테고리와 순서만 바꾼다. 다른 값은 그대로 두고, 배치에 없는 메뉴는 뒤에 남긴다. */
export function applyLayout(
    menus: MenuItem[],
    layout: MenuOrderGroup[],
): MenuItem[] {
    const rest = new Map(menus.map((m) => [m.menuId, m]));
    const ordered: MenuItem[] = [];
    for (const { menuCategoryId, menuIds } of layout) {
        for (const menuId of menuIds) {
            const menu = rest.get(menuId);
            if (menu) {
                ordered.push({ ...menu, menuCategoryId });
                rest.delete(menuId);
            }
        }
    }
    return [...ordered, ...rest.values()];
}

/** 저장한 메뉴를 반영한다. 새 메뉴와 카테고리가 바뀐 메뉴는 맨 뒤로 보낸다. */
export function upsertMenu(menus: MenuItem[], saved: MenuItem): MenuItem[] {
    const before = menus.find((m) => m.menuId === saved.menuId);
    if (before && before.menuCategoryId === saved.menuCategoryId) {
        return menus.map((m) => (m.menuId === saved.menuId ? saved : m));
    }
    return [...menus.filter((m) => m.menuId !== saved.menuId), saved];
}

/** 카테고리를 지웠을 때: 그 메뉴들을 순서대로 "분류 없음"의 맨 뒤로 옮긴다. */
export function uncategorize(
    menus: MenuItem[],
    menuCategoryId: number,
): MenuItem[] {
    return [
        ...menus.filter((m) => m.menuCategoryId !== menuCategoryId),
        ...menus
            .filter((m) => m.menuCategoryId === menuCategoryId)
            .map((m) => ({ ...m, menuCategoryId: null })),
    ];
}
