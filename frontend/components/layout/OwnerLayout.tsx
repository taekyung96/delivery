"use client";

import { usePathname } from "next/navigation";
import { useRef, useState, type ReactNode } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { PictureFrame } from "@/components/common/PictureFrame";
import { AppMobileDrawer } from "@/components/layout/AppMobileDrawer";
import { AppMobileTopBar } from "@/components/layout/AppMobileTopBar";
import { AppSidebar } from "@/components/layout/AppSidebar";
import { MobileTopBarProvider } from "@/components/layout/MobileTopBarContext";
import { OwnerProfileMenu } from "@/components/layout/OwnerProfileMenu";
import {
    OwnerNoticeUnreadProvider,
    useNoticeUnread,
} from "@/components/layout/OwnerNoticeUnreadProvider";
import {
    OwnerOrdersProvider,
    useOwnerOrders,
} from "@/components/layout/OwnerOrdersProvider";
import {
    OwnerStoreProvider,
    useOwnerStore,
} from "@/components/layout/OwnerStoreProvider";
import { usePasswordChangeGuard } from "@/hooks/usePasswordChangeGuard";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { OWNER_MENU } from "@/lib/constants/ownerMenu";
import { menuTitleFor } from "@/lib/utils/menu";

const DRAWER_ID = "owner-mobile-drawer";

/**
 * 사장님 화면 공통 레이아웃.
 * 태블릿·PC(768px 이상): 왼쪽 고정 사이드바(접을 수 있는 메뉴·프로필 메뉴) + 오른쪽 본문.
 * 모바일(768px 미만): 위쪽 바 + ≡ 버튼으로 여는 서랍식 사이드바.
 * 로그인한 사장님만 볼 수 있다. 로그인 화면(/owner/login)은 이 레이아웃 밖에 있다.
 */
export function OwnerLayout({ children }: { children: ReactNode }) {
    const { user } = useRoleGuard("OWNER", LOGIN_PATH.OWNER);
    usePasswordChangeGuard(user);

    // 비밀번호를 먼저 바꿔야 하는 계정은 usePasswordChangeGuard가 이동시키는 동안 (main) 화면을 그리지 않는다
    if (!user || user.passwordChangeReason) {
        return <PageLoading message="로그인 상태를 확인하고 있어요" />;
    }

    // 가게 정보(영업 상태 포함)는 로그인이 확인된 뒤에만 불러온다 — 사이드바 카드·빠른 변경·가게
    // 관리 화면이 이 값을 함께 본다(O1)
    return (
        <OwnerStoreProvider>
            <OwnerOrdersProvider>
                <OwnerNoticeUnreadProvider>
                    <OwnerLayoutShell userName={user.userName}>
                        {children}
                    </OwnerLayoutShell>
                </OwnerNoticeUnreadProvider>
            </OwnerOrdersProvider>
        </OwnerStoreProvider>
    );
}

/** 로그인·가게 정보가 준비된 뒤의 실제 레이아웃 뼈대. `useOwnerStore`로 내 가게 카드를 채운다. */
function OwnerLayoutShell({
    userName,
    children,
}: {
    userName: string;
    children: ReactNode;
}) {
    const { store } = useOwnerStore();
    const { board } = useOwnerOrders();
    const newOrderCount = board?.newOrders.length ?? 0;
    const { count: unreadCount } = useNoticeUnread();
    const badges = {
        "/owner": { count: newOrderCount, label: `새 주문 ${newOrderCount}건` },
        "/owner/notices": {
            count: unreadCount,
            label: `안 읽은 공지 ${unreadCount}개`,
        },
    };
    const pathname = usePathname();
    const [drawerOpen, setDrawerOpen] = useState(false);
    const menuButtonRef = useRef<HTMLButtonElement>(null);

    // 경로가 바뀌면(메뉴 이동·뒤로가기 등) 서랍을 닫는다. 렌더링 중에 바로 반영해 효과(effect) 한 번을 아낀다
    const [closedForPathname, setClosedForPathname] = useState(pathname);
    if (pathname !== closedForPathname) {
        setClosedForPathname(pathname);
        setDrawerOpen(false);
    }

    const storeCard = store && (
        <div className="mx-3 mt-3 flex shrink-0 items-center gap-2.5 rounded-md bg-bg-muted p-2.5">
            <PictureFrame
                src={store.imageUrl}
                alt=""
                placeholderLabel=""
                shape="square"
                className="size-8 shrink-0 rounded-sm! bg-border-strong!"
            />
            <span className="flex min-w-0 flex-col">
                <strong className="truncate text-label font-bold text-text-primary">
                    {store.storeName}
                </strong>
                <span className="text-micro text-text-tertiary">내 가게</span>
            </span>
        </div>
    );
    const bottomSlot = <OwnerProfileMenu userName={userName} />;

    return (
        <MobileTopBarProvider>
            <div
                data-compact
                className="flex min-h-screen flex-1 flex-col md:flex-row"
            >
                <AppMobileTopBar
                    title={menuTitleFor(OWNER_MENU, pathname, "사장님")}
                    open={drawerOpen}
                    onMenuOpen={() => setDrawerOpen(true)}
                    menuButtonRef={menuButtonRef}
                    drawerId={DRAWER_ID}
                    alert={
                        newOrderCount > 0 && pathname !== "/owner"
                            ? `새 주문 ${newOrderCount}건`
                            : undefined
                    }
                />
                <AppMobileDrawer
                    open={drawerOpen}
                    onClose={() => setDrawerOpen(false)}
                    menuButtonRef={menuButtonRef}
                    menu={OWNER_MENU}
                    badges={badges}
                    pathname={pathname}
                    homeHref="/owner/home"
                    storeCard={storeCard}
                    bottomSlot={bottomSlot}
                    navLabel="사장님 메뉴"
                    drawerId={DRAWER_ID}
                    drawerLabel="사장님 메뉴"
                />
                <AppSidebar
                    menu={OWNER_MENU}
                    badges={badges}
                    pathname={pathname}
                    homeHref="/owner/home"
                    storeCard={storeCard}
                    bottomSlot={bottomSlot}
                    navLabel="사장님 메뉴"
                />
                <main className="flex min-w-0 flex-1 flex-col">{children}</main>
            </div>
        </MobileTopBarProvider>
    );
}
