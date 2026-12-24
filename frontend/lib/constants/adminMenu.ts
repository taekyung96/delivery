import type { AppMenuItem } from "@/lib/utils/menu";
import type { AdminMenuCode, AdminMyMenu } from "@/types/adminStaff";

/** 메뉴 코드별 주소·아이콘. 이름·묶음·순서는 서버(`/api/admin/me/menus`)에서 받는다. */
export const ADMIN_MENU_LINKS: Record<
    AdminMenuCode,
    Pick<AppMenuItem, "href" | "icon" | "activePrefix">
> = {
    OWNER: { href: "/admin/owners", icon: "person" },
    STORE: { href: "/admin/stores", icon: "shop" },
    ORDER: { href: "/admin/orders", icon: "receipt" },
    MAIL: {
        href: "/admin/mail/campaigns",
        activePrefix: "/admin/mail",
        icon: "mail",
    },
    NOTICE: { href: "/admin/notices", icon: "notice" },
    LOGIN_HISTORY: { href: "/admin/logins", icon: "history" },
    AUDIT: { href: "/admin/audits", icon: "audit" },
    CODE: { href: "/admin/codes", icon: "code" },
    STAFF: { href: "/admin/staff", icon: "shield" },
    SETTING: { href: "/admin/settings", icon: "settings" },
    IP_ACCESS: { href: "/admin/ip-access", icon: "globe" },
};

/** 서버 응답을 사이드바 메뉴 항목으로 바꾼다. */
export function toAdminMenuItems(menu: AdminMyMenu): AppMenuItem[] {
    return menu.groups.flatMap((group) =>
        group.menus.map((item) => ({
            label: item.menuName,
            group: group.groupName,
            ...ADMIN_MENU_LINKS[item.menuCode],
        })),
    );
}

/** 주소가 속한 메뉴. 어느 메뉴에도 속하지 않으면(첫 화면 등) undefined. */
export function adminMenuCodeOf(pathname: string): AdminMenuCode | undefined {
    return (Object.keys(ADMIN_MENU_LINKS) as AdminMenuCode[]).find((code) => {
        const link = ADMIN_MENU_LINKS[code];
        const prefix = link.activePrefix ?? link.href;
        return pathname === prefix || pathname.startsWith(`${prefix}/`);
    });
}
