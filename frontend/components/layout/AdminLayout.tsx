"use client";

import { usePathname } from "next/navigation";
import { useRef, useState, type ReactNode } from "react";
import { Spinner } from "@/components/common/Spinner";
import { AppMobileDrawer } from "@/components/layout/AppMobileDrawer";
import { AppMobileTopBar } from "@/components/layout/AppMobileTopBar";
import { AppSidebarContent } from "@/components/layout/AppSidebarContent";
import { LogoutButton } from "@/components/layout/LogoutButton";
import { MobileTopBarProvider } from "@/components/layout/MobileTopBarContext";
import { usePasswordChangeGuard } from "@/hooks/usePasswordChangeGuard";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { ADMIN_MENU } from "@/lib/constants/adminMenu";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { menuTitleFor } from "@/lib/utils/menu";

const DRAWER_ID = "admin-mobile-drawer";

/**
 * 운영자 화면 공통 레이아웃. 사장님 화면과 같은 배치 — 태블릿·PC는 왼쪽 고정 사이드바, 모바일은
 * 위쪽 바 + 서랍(아rule). 로그인한 운영자만 볼 수 있다. 로그인 화면(/admin/login)은 이 레이아웃 밖에 있다.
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
        return (
            <p
                role="status"
                className="flex items-center gap-2 p-6 text-body-sm text-text-secondary"
            >
                <Spinner size="sm" />
                로그인 상태를 확인하고 있어요
            </p>
        );
    }

    // 운영자는 사장님과 달리 로고 아래 이름 없이 "운영자"만 보여주고, 메뉴 아래에 "운영자 · 로그아웃"을
    // 구분선과 함께 보여준다 (시안 aRule).
    const bottomSlot = (
        <div className="flex items-center justify-between gap-2 border-t border-border-default px-3 py-3">
            <span className="text-label text-text-secondary">운영자</span>
            <LogoutButton variant="text" loginPath={LOGIN_PATH.ADMIN} />
        </div>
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
                    subtitle="운영자"
                    bottomSlot={bottomSlot}
                    navLabel="운영자 메뉴"
                    drawerId={DRAWER_ID}
                    drawerLabel="운영자 메뉴"
                />
                {/* 폭: 태블릿 200px(시안), PC는 화면이 넓어 240px(1024~)·280px(1280~)로 넓힌다 (사장님과 동일) */}
                <aside className="hidden w-50 shrink-0 flex-col gap-1 border-r border-border-default bg-bg-subtle px-3 py-5 md:flex lg:w-60 xl:w-70">
                    <AppSidebarContent
                        menu={ADMIN_MENU}
                        pathname={pathname}
                        subtitle="운영자"
                        bottomSlot={bottomSlot}
                        navLabel="운영자 메뉴"
                    />
                </aside>
                <main className="flex min-w-0 flex-1 flex-col">{children}</main>
            </div>
        </MobileTopBarProvider>
    );
}
