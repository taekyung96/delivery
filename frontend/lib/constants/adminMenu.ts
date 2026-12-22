import type { AppMenuItem } from "@/lib/utils/menu";

/**
 * 운영자 사이드바 메뉴 목록. 화면이 있는 항목만 둔다.
 */
export const ADMIN_MENU: AppMenuItem[] = [
    { label: "사장님 관리", href: "/admin/owners", icon: "person" },
    { label: "가게 조회", href: "/admin/stores", icon: "shop" },
    { label: "주문 조회", href: "/admin/orders", icon: "receipt" },
    {
        label: "메일 관리",
        href: "/admin/mail/campaigns",
        activePrefix: "/admin/mail",
        icon: "mail",
    },
    { label: "로그인 이력", href: "/admin/logins", icon: "history" },
];
