import type { AppMenuItem } from "@/lib/utils/menu";

/**
 * 운영자 사이드바 메뉴 목록. 화면이 있는 항목만 둔다.
 */
export const ADMIN_MENU: AppMenuItem[] = [
    {
        label: "사장님 관리",
        group: "회원·가게",
        href: "/admin/owners",
        icon: "person",
    },
    {
        label: "가게 조회",
        group: "회원·가게",
        href: "/admin/stores",
        icon: "shop",
    },
    {
        label: "주문 조회",
        group: "운영",
        href: "/admin/orders",
        icon: "receipt",
    },
    {
        label: "메일 관리",
        group: "운영",
        href: "/admin/mail/campaigns",
        activePrefix: "/admin/mail",
        icon: "mail",
    },
    {
        label: "공지·이벤트",
        group: "운영",
        href: "/admin/notices",
        icon: "notice",
    },
    {
        label: "로그인 이력",
        group: "기록·설정",
        href: "/admin/logins",
        icon: "history",
    },
    {
        label: "작업 기록",
        group: "기록·설정",
        href: "/admin/audits",
        icon: "audit",
    },
    {
        label: "공통 코드",
        group: "기록·설정",
        href: "/admin/codes",
        icon: "code",
    },
    {
        label: "시스템 설정",
        group: "기록·설정",
        href: "/admin/settings",
        icon: "settings",
    },
];
