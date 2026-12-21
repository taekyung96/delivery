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
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { OWNER_MENU } from "@/lib/constants/ownerMenu";
import { menuTitleFor } from "@/lib/utils/menu";

const DRAWER_ID = "owner-mobile-drawer";

/**
 * 사장님 화면 공통 레이아웃.
 * 태블릿·PC(768px 이상): 왼쪽 고정 사이드바(로고·메뉴·로그아웃) + 오른쪽 본문.
 * 모바일(768px 미만): 위쪽 바 + ≡ 버튼으로 여는 서랍식 사이드바.
 * 로그인한 사장님만 볼 수 있다. 로그인 화면(/owner/login)은 이 레이아웃 밖에 있다.
 */
export function OwnerLayout({ children }: { children: ReactNode }) {
    const { user } = useRoleGuard("OWNER", LOGIN_PATH.OWNER);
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

    const subtitle = `사장님 · ${user.userName}`;
    const bottomSlot = (
        <LogoutButton variant="text" loginPath={LOGIN_PATH.OWNER} />
    );

    return (
        <MobileTopBarProvider>
            <div className="flex min-h-screen flex-1 flex-col md:flex-row">
                <AppMobileTopBar
                    title={menuTitleFor(OWNER_MENU, pathname, "사장님")}
                    open={drawerOpen}
                    onMenuOpen={() => setDrawerOpen(true)}
                    menuButtonRef={menuButtonRef}
                    drawerId={DRAWER_ID}
                />
                <AppMobileDrawer
                    open={drawerOpen}
                    onClose={() => setDrawerOpen(false)}
                    menuButtonRef={menuButtonRef}
                    menu={OWNER_MENU}
                    pathname={pathname}
                    subtitle={subtitle}
                    bottomSlot={bottomSlot}
                    navLabel="사장님 메뉴"
                    drawerId={DRAWER_ID}
                    drawerLabel="사장님 메뉴"
                />
                {/* 폭: 태블릿 200px(시안), PC는 화면이 넓어 240px(1024~)·280px(1280~)로 넓힌다 (docs/design/screens.md) */}
                <aside className="hidden w-50 shrink-0 flex-col gap-1 border-r border-border-default bg-bg-subtle px-3 py-5 md:flex lg:w-60 xl:w-70">
                    <AppSidebarContent
                        menu={OWNER_MENU}
                        pathname={pathname}
                        subtitle={subtitle}
                        bottomSlot={bottomSlot}
                        navLabel="사장님 메뉴"
                    />
                </aside>
                <main className="flex min-w-0 flex-1 flex-col">{children}</main>
            </div>
        </MobileTopBarProvider>
    );
}
