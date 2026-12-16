export type OwnerMenuIcon = "receipt" | "store" | "list";

export interface OwnerMenuItem {
    label: string;
    href: string;
    icon: OwnerMenuIcon;
}

/** 사장님 사이드바 메뉴 목록. 항목이 늘어나면 이 배열에만 추가한다. */
export const OWNER_MENU: OwnerMenuItem[] = [
    { label: "주문 접수", href: "/owner", icon: "receipt" },
    { label: "가게 관리", href: "/owner/store", icon: "store" },
    { label: "메뉴 관리", href: "/owner/menu", icon: "list" },
];

/** 메뉴 항목이 현재 화면인지 판단한다. "/owner"는 정확히 일치할 때만, 나머지는 하위 경로도 포함한다. */
export function isOwnerMenuActive(href: string, pathname: string): boolean {
    if (href === "/owner") {
        return pathname === "/owner";
    }
    return pathname.startsWith(href);
}

/** 현재 경로에 맞는 메뉴 라벨. 모바일 위쪽 바 제목에 쓴다. 일치하는 메뉴가 없으면 "사장님". */
export function ownerMenuTitleFor(pathname: string): string {
    return (
        OWNER_MENU.find((item) => isOwnerMenuActive(item.href, pathname))
            ?.label ?? "사장님"
    );
}
