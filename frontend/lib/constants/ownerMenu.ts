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
