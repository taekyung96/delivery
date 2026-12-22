import type { AppMenuItem } from "@/lib/utils/menu";

/** 사장님 사이드바 메뉴 목록. 항목이 늘어나면 이 배열에만 추가한다. */
export const OWNER_MENU: AppMenuItem[] = [
    {
        label: "주문 접수",
        group: "주문",
        href: "/owner",
        icon: "receipt",
        exact: true,
    },
    {
        label: "지난 주문",
        group: "주문",
        href: "/owner/orders",
        icon: "history",
    },
    { label: "가게 관리", group: "가게", href: "/owner/store", icon: "store" },
    { label: "메뉴 관리", group: "가게", href: "/owner/menu", icon: "list" },
];
