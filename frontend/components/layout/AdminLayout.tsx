"use client";

import { usePathname } from "next/navigation";
import { useEffect, useRef, useState, type ReactNode } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { AppMobileDrawer } from "@/components/layout/AppMobileDrawer";
import { AppMobileTopBar } from "@/components/layout/AppMobileTopBar";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { AdminIpBlocked } from "@/components/layout/AdminIpBlocked";
import { AdminMenuContext } from "@/components/layout/AdminMenuContext";
import { AdminNoPermission } from "@/components/layout/AdminNoPermission";
import { IdleLogout } from "@/components/layout/IdleLogout";
import { MobileTopBarProvider } from "@/components/layout/MobileTopBarContext";
import { ProfileMenu } from "@/components/layout/ProfileMenu";
import { useLoad } from "@/hooks/useLoad";
import { usePasswordChangeGuard } from "@/hooks/usePasswordChangeGuard";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { fetchMyAdminMenu } from "@/lib/api/adminStaff";
import { IP_NOT_ALLOWED_EVENT, MENU_FORBIDDEN_EVENT } from "@/lib/api/client";
import { adminMenuCodeOf, toAdminMenuItems } from "@/lib/constants/adminMenu";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { menuTitleFor } from "@/lib/utils/menu";

const DRAWER_ID = "admin-mobile-drawer";

/**
 * 운영자 화면 공통 레이아웃. 사장님 화면과 같은 배치 — 태블릿·PC는 왼쪽 고정 사이드바, 모바일은
 * 위쪽 바 + 서랍(aRule). 로그인한 운영자만 볼 수 있다. 로그인 화면(/admin/login)은 이 레이아웃 밖에 있다.
 */
export function AdminLayout({ children }: { children: ReactNode }) {
    const { user } = useRoleGuard("ADMIN", LOGIN_PATH.ADMIN);
    usePasswordChangeGuard(user);
    const pathname = usePathname();
    const [drawerOpen, setDrawerOpen] = useState(false);
    const menuButtonRef = useRef<HTMLButtonElement>(null);

    // 경로가 바뀌면(메뉴 이동·뒤로가기 등) 서랍을 닫는다. 렌더링 중에 바로 반영해 효과(effect) 한 번을 아낀다
    const [closedForPathname, setClosedForPathname] = useState(pathname);
    if (pathname !== closedForPathname) {
        setClosedForPathname(pathname);
        setDrawerOpen(false);
    }

    const signedIn = Boolean(user && !user.passwordChangeReason);
    const myMenu = useLoad(
        String(signedIn),
        () => (signedIn ? fetchMyAdminMenu() : Promise.resolve(null)),
        "메뉴를 불러오지 못했어요",
    );
    const reloadMenu = myMenu.reload;
    // 그사이 권한이 바뀌었으면 메뉴를 다시 받는다 — 지금 화면이 빠졌으면 아래에서 권한 없음이 된다
    useEffect(() => {
        window.addEventListener(MENU_FORBIDDEN_EVENT, reloadMenu);
        return () =>
            window.removeEventListener(MENU_FORBIDDEN_EVENT, reloadMenu);
    }, [reloadMenu]);

    // 쓰는 도중에 제한이 켜지거나 IP가 바뀌어도 다음 요청에서 막힘 화면으로 바꾼다 (ADR 0045)
    const [blockedIp, setBlockedIp] = useState<string | null>(null);
    useEffect(() => {
        const handleBlocked = (event: Event) =>
            setBlockedIp((event as CustomEvent<string>).detail);
        window.addEventListener(IP_NOT_ALLOWED_EVENT, handleBlocked);
        return () =>
            window.removeEventListener(IP_NOT_ALLOWED_EVENT, handleBlocked);
    }, []);

    if (blockedIp !== null) {
        return (
            <AdminIpBlocked
                clientIp={blockedIp}
                onRetry={() => window.location.reload()}
            />
        );
    }
    // 비밀번호를 먼저 바꿔야 하는 계정은 usePasswordChangeGuard가 이동시키는 동안 (main) 화면을 그리지 않는다
    if (!user || user.passwordChangeReason) {
        return <PageLoading message="로그인 상태를 확인하고 있어요" />;
    }
    const menu = myMenu.data;
    if (!menu) {
        return myMenu.error ? (
            <p role="alert" className="p-6 text-body-sm text-danger-text">
                {myMenu.error}
            </p>
        ) : (
            <PageLoading message="메뉴를 불러오고 있어요" />
        );
    }
    const items = toAdminMenuItems(menu);
    const code = adminMenuCodeOf(pathname);
    const forbidden =
        code !== undefined &&
        !menu.groups.some((g) => g.menus.some((m) => m.menuCode === code));

    // 메뉴 아래 프로필 메뉴에 이름·역할·로그아웃을 둔다 (시안 AdminProfileMenu, 2026-12-22)
    const bottomSlot = (
        <ProfileMenu
            userName={user.userName}
            status={menu.roleName}
            loginPath={LOGIN_PATH.ADMIN}
        />
    );

    return (
        <AdminMenuContext value={{ menu, reload: reloadMenu }}>
            <MobileTopBarProvider>
                <div
                    data-compact
                    className="flex min-h-screen flex-1 flex-col md:flex-row"
                >
                    <AppMobileTopBar
                        title={
                            forbidden
                                ? menu.menuNames[code]
                                : menuTitleFor(items, pathname, "운영자")
                        }
                        open={drawerOpen}
                        onMenuOpen={() => setDrawerOpen(true)}
                        menuButtonRef={menuButtonRef}
                        drawerId={DRAWER_ID}
                    />
                    <AppMobileDrawer
                        open={drawerOpen}
                        onClose={() => setDrawerOpen(false)}
                        menuButtonRef={menuButtonRef}
                        menu={items}
                        pathname={pathname}
                        homeHref="/admin"
                        bottomSlot={bottomSlot}
                        navLabel="운영자 메뉴"
                        drawerId={DRAWER_ID}
                        drawerLabel="운영자 메뉴"
                    />
                    <AppSidebar
                        menu={items}
                        pathname={pathname}
                        homeHref="/admin"
                        bottomSlot={bottomSlot}
                        navLabel="운영자 메뉴"
                    />
                    <main className="flex min-w-0 flex-1 flex-col">
                        {forbidden ? (
                            <AdminNoPermission title={menu.menuNames[code]} />
                        ) : (
                            children
                        )}
                    </main>
                    <IdleLogout />
                </div>
            </MobileTopBarProvider>
        </AdminMenuContext>
    );
}
