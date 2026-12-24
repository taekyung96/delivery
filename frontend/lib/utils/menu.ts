/** 사이드바·서랍 메뉴 아이콘 키. 선이 여러 개면 AppSidebarContent가 path를 여러 개 그린다. */
export type AppMenuIcon =
    | "receipt"
    | "store"
    | "list"
    | "person"
    | "mail"
    | "shop"
    | "history"
    | "audit"
    | "notice"
    | "settings"
    | "code"
    | "shield"
    | "globe"
    | "home"
    | "chart"
    | "card";

/**
 * 역할 공용 사이드바 메뉴 1개. 사장님(OWNER_MENU)·운영자(ADMIN_MENU)가 같은 모양을 쓴다 (D7).
 */
export interface AppMenuItem {
    label: string;
    href: string;
    icon: AppMenuIcon;
    /** 묶음 이름. 같은 묶음의 항목은 배열에서 이어서 둔다. 빈 문자열이면 이름 줄을 그리지 않는다. */
    group: string;
    /** true면 pathname이 href와 정확히 같을 때만 active — 하위 경로를 가진 다른 메뉴와 겹치지 않게 한다. */
    exact?: boolean;
    /** href 대신 이 경로로 시작하면 active — 여러 하위 화면을 가진 메뉴에 쓴다. */
    activePrefix?: string;
}

/** 메뉴 항목이 현재 화면인지 판단한다. */
export function isMenuActive(item: AppMenuItem, pathname: string): boolean {
    return item.exact
        ? pathname === item.href
        : pathname.startsWith(item.activePrefix ?? item.href);
}

/** 현재 경로에 맞는 메뉴 라벨(모바일 위쪽 바 제목). 일치하는 메뉴가 없으면 fallback. */
export function menuTitleFor(
    menu: AppMenuItem[],
    pathname: string,
    fallback: string,
): string {
    return menu.find((item) => isMenuActive(item, pathname))?.label ?? fallback;
}
