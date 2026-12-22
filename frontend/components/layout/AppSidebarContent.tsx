import Link from "next/link";
import type { ReactNode } from "react";
import { CountPill } from "@/components/common/CountPill";
import { Logo, type LogoSize } from "@/components/common/Logo";
import {
    isMenuActive,
    type AppMenuIcon,
    type AppMenuItem,
} from "@/lib/utils/menu";

/** 메뉴 아이콘 키 → 시안의 선 아이콘 경로(d). 선이 여러 개면 path를 여러 개 그린다. */
const MENU_ICON_PATHS: Record<AppMenuIcon, string[]> = {
    receipt: ["M6 3h12v18l-3-2-3 2-3-2-3 2z", "M9 8h6M9 12h6"],
    store: ["M4 10l1.5-5h13L20 10", "M5 10v10h14V10", "M4 10h16"],
    list: ["M4 6h16M4 12h16M4 18h10"],
    mail: ["M4 6h16v12H4z", "M4 7l8 6 8-6"],
    shop: ["M3 9l1.5-5h15L21 9M3 9v11h18V9M3 9h18M9 20v-6h6v6"],
    history: ["M12 7v5l3 2M3.5 12a8.5 8.5 0 1 0 2.5-6M3 4v4h4"],
    person: [
        "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1M17 3.5a4 4 0 0 1 0 7M22 21v-1a6 6 0 0 0-4-5.6",
    ],
};

interface AppSidebarContentProps {
    menu: AppMenuItem[];
    /** 메뉴 옆에 보여줄 건수(href → 건수). 0이면 그리지 않는다. */
    badges?: Record<string, number>;
    pathname: string;
    /** 로고 아래에 보여줄 한 줄(예: "사장님 · 김민준"). 비우면 그리지 않는다(운영자 — 계정 카드가 대신 보여준다). */
    subtitle?: string;
    /** 로고 크기. 기본 small(사장님 시안), 운영자는 title(시안 2026-12-21). */
    logoSize?: LogoSize;
    /** 메뉴 아래 영역. 기본은 로그아웃 버튼만이지만, 운영자처럼 계정 표시를 함께 보여줄 때 커스텀한다. */
    bottomSlot: ReactNode;
    /** 메뉴 nav의 aria-label (예: "사장님 메뉴", "운영자 메뉴"). */
    navLabel: string;
    /** 메뉴 항목을 눌렀을 때 (모바일 서랍을 닫는 용도) */
    onNavigate?: () => void;
    /** 로고 옆에 추가로 놓을 요소. 모바일 서랍의 닫기 버튼에만 쓴다. */
    headerEnd?: ReactNode;
}

/**
 * 역할 공용 사이드바·서랍 내용: 로고·부제, 메뉴, 메뉴 아래 영역 (D7).
 * 태블릿·PC 고정 사이드바(`OwnerLayout`·`AdminLayout`)와 모바일 서랍(`AppMobileDrawer`)이 이 컴포넌트
 * 하나를 그대로 쓴다. 메뉴 목록·부제·메뉴 아래 영역은 props로 역할마다 다르게 넣는다.
 */
export function AppSidebarContent({
    menu,
    badges,
    pathname,
    subtitle,
    logoSize = "small",
    bottomSlot,
    navLabel,
    onNavigate,
    headerEnd,
}: AppSidebarContentProps) {
    return (
        <>
            <div className="flex flex-col gap-1 px-3 pt-1 pb-5">
                <div className="flex items-center justify-between">
                    <Logo size={logoSize} />
                    {headerEnd}
                </div>
                {subtitle && (
                    <p className="text-caption text-text-tertiary">
                        {subtitle}
                    </p>
                )}
            </div>
            <nav aria-label={navLabel} className="flex flex-col gap-1">
                {menu.map((item) => {
                    const active = isMenuActive(item, pathname);
                    const badge = badges?.[item.href] ?? 0;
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
                            <span className="flex-1">{item.label}</span>
                            {badge > 0 && <CountPill count={badge} highlight />}
                        </Link>
                    );
                })}
            </nav>
            <div className="flex-1" />
            {bottomSlot}
        </>
    );
}
