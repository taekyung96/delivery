import type { AppMenuItem } from "@/lib/utils/menu";

/**
 * 운영자 사이드바 메뉴 목록 (ADR 계획 §0). 사장님 관리·메일 관리 — 가게 조회·주문 조회·
 * 로그인 이력(2차)은 아직 화면이 없어 빈 링크를 두지 않는다.
 */
export const ADMIN_MENU: AppMenuItem[] = [
    { label: "사장님 관리", href: "/admin/owners", icon: "person" },
    {
        label: "메일 관리",
        href: "/admin/mail/campaigns",
        activePrefix: "/admin/mail",
        icon: "mail",
    },
];
