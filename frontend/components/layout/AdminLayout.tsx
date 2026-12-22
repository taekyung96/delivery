"use client";

import { usePathname } from "next/navigation";
import { useRef, useState, type ReactNode } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { AppMobileDrawer } from "@/components/layout/AppMobileDrawer";
import { AppMobileTopBar } from "@/components/layout/AppMobileTopBar";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { IdleLogout } from "@/components/layout/IdleLogout";
import { MobileTopBarProvider } from "@/components/layout/MobileTopBarContext";
import { ProfileMenu } from "@/components/layout/ProfileMenu";
import { usePasswordChangeGuard } from "@/hooks/usePasswordChangeGuard";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { ADMIN_MENU } from "@/lib/constants/adminMenu";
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

    // 비밀번호를 먼저 바꿔야 하는 계정은 usePasswordChangeGuard가 이동시키는 동안 (main) 화면을 그리지 않는다
    if (!user || user.passwordChangeReason) {
        return <PageLoading message="로그인 상태를 확인하고 있어요" />;
    }

    // 메뉴 아래 프로필 메뉴에 이름·역할·로그아웃을 둔다 (시안 AdminProfileMenu, 2026-12-22)
    const bottomSlot = (
        <ProfileMenu
            userName={user.userName}
            status="운영자 계정"
            loginPath={LOGIN_PATH.ADMIN}
        />
    );

    return (
        <MobileTopBarProvider>
            <div className="flex min-h-screen flex-1 flex-col md:flex-row">
                <AppMobileTopBar
                    title={menuTitleFor(ADMIN_MENU, pathname, "운영자")}
                    open={drawerOpen}
                    onMenuOpen={() => setDrawerOpen(true)}
                    menuButtonRef={menuButtonRef}
                    drawerId={DRAWER_ID}
                />
                <AppMobileDrawer
                    open={drawerOpen}
                    onClose={() => setDrawerOpen(false)}
                    menuButtonRef={menuButtonRef}
                    menu={ADMIN_MENU}
                    pathname={pathname}
                    homeHref="/admin"
                    bottomSlot={bottomSlot}
                    navLabel="운영자 메뉴"
                    drawerId={DRAWER_ID}
                    drawerLabel="운영자 메뉴"
                />
                <AppSidebar
                    menu={ADMIN_MENU}
                    pathname={pathname}
                    homeHref="/admin"
                    bottomSlot={bottomSlot}
                    navLabel="운영자 메뉴"
                />
                <main className="flex min-w-0 flex-1 flex-col">{children}</main>
                <IdleLogout />
            </div>
        </MobileTopBarProvider>
    );
}
