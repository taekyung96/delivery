import Link from "next/link";
import type { ReactNode } from "react";
import { Logo } from "@/components/common/Logo";
import { LogoutButton } from "@/components/layout/LogoutButton";
import {
    isOwnerMenuActive,
    OWNER_MENU,
    type OwnerMenuIcon,
} from "@/lib/constants/ownerMenu";

/** 메뉴 아이콘 키 → 시안의 선 아이콘 경로(d). 선이 여러 개면 path를 여러 개 그린다. */
const MENU_ICON_PATHS: Record<OwnerMenuIcon, string[]> = {
    receipt: ["M6 3h12v18l-3-2-3 2-3-2-3 2z", "M9 8h6M9 12h6"],
    store: ["M4 10l1.5-5h13L20 10", "M5 10v10h14V10", "M4 10h16"],
    list: ["M4 6h16M4 12h16M4 18h10"],
};

interface OwnerSidebarContentProps {
    nickname: string;
    pathname: string;
    /** 로그인 화면 경로 (로그아웃용) */
    loginPath: string;
    /** 메뉴 항목을 눌렀을 때 (모바일 서랍을 닫는 용도) */
    onNavigate?: () => void;
    /** 로고 옆에 추가로 놓을 요소. 모바일 서랍의 닫기 버튼에만 쓴다. */
    headerEnd?: ReactNode;
}

/**
 * 사장님 사이드바·서랍 공용 내용: 로고·가게 표시, 메뉴, 로그아웃.
 * 태블릿·PC 고정 사이드바(`OwnerLayout`)와 모바일 서랍(`OwnerMobileDrawer`)이 이 컴포넌트 하나를 그대로 쓴다.
 */
export function OwnerSidebarContent({
    nickname,
    pathname,
    loginPath,
    onNavigate,
    headerEnd,
}: OwnerSidebarContentProps) {
    return (
        <>
            <div className="flex flex-col gap-1 px-3 pt-1 pb-5">
                <div className="flex items-center justify-between">
                    <Logo size="small" />
                    {headerEnd}
                </div>
                <p className="text-caption text-text-tertiary">
                    사장님 · {nickname}
                </p>
            </div>
            <nav aria-label="사장님 메뉴" className="flex flex-col gap-1">
                {OWNER_MENU.map((item) => {
                    const active = isOwnerMenuActive(item.href, pathname);
                    return (
                        <Link
                            key={item.href}
                            href={item.href}
                            aria-current={active ? "page" : undefined}
                            onClick={onNavigate}
                            className={`flex min-h-12 shrink-0 items-center gap-2 rounded-md px-3 text-body-sm lg:text-body ${
                                active
                                    ? "bg-primary-subtle font-bold text-primary"
                                    : "font-medium text-text-secondary"
                            }`}
                        >
                            <svg
                                viewBox="0 0 24 24"
                                aria-hidden="true"
                                className="size-5 shrink-0"
                                fill="none"
                                stroke="currentColor"
                                strokeWidth="2"
                                strokeLinecap="round"
                            >
                                {MENU_ICON_PATHS[item.icon].map((d) => (
                                    <path key={d} d={d} />
                                ))}
                            </svg>
                            {item.label}
                        </Link>
                    );
                })}
            </nav>
            <div className="flex-1" />
            <LogoutButton variant="text" loginPath={loginPath} />
        </>
    );
}
