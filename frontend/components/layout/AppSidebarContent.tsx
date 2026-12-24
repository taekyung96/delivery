import Link from "next/link";
import { Fragment, useContext, type ReactNode } from "react";
import { CountPill } from "@/components/common/CountPill";
import { Logo } from "@/components/common/Logo";
import { RailTooltip } from "@/components/common/RailTooltip";
import { SidebarCollapsedContext } from "@/hooks/useSidebarCollapse";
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
    notice: ["M4 10v4h3l6 4V6l-6 4zM17 9a4 4 0 0 1 0 6"],
    audit: ["M6 4h12v16H6zM9 9h6M9 13h6M9 17h3"],
    settings: ["M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4"],
    code: ["M4 6h16M4 12h16M4 18h10M18 16v4M16 18h4"],
    shield: ["M12 3l8 3v5c0 5-3.5 8.5-8 10-4.5-1.5-8-5-8-10V6zM9 12l2 2 4-4"],
    globe: [
        "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z",
        "M3 12h18M12 3c2.5 2.5 3.5 5.5 3.5 9s-1 6.5-3.5 9c-2.5-2.5-3.5-5.5-3.5-9s1-6.5 3.5-9z",
    ],
    home: ["M4 11l8-7 8 7v9h-5v-6H9v6H4z"],
    chart: ["M4 20h16M7 16v-5M12 16V6M17 16v-8"],
    card: ["M4 6h16v13H4zM4 10h16M15 15h2"],
    person: [
        "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1M17 3.5a4 4 0 0 1 0 7M22 21v-1a6 6 0 0 0-4-5.6",
    ],
};

/** 왼쪽 메뉴·서랍의 바탕색과 메뉴 항목 색. */
export const SIDEBAR_TONE = {
    surface: "bg-white",
    active: "bg-primary font-bold text-text-on-primary",
    idle: "font-medium text-text-secondary hover:bg-bg-muted",
};

export interface MenuBadge {
    count: number;
    /** 읽어 주는 이름 (예: "새 주문 2건"). */
    label: string;
}

export interface AppSidebarContentProps {
    menu: AppMenuItem[];
    /** 메뉴 옆에 보여줄 건수(href → 건수). 0이면 그리지 않는다. */
    badges?: Record<string, MenuBadge>;
    pathname: string;
    /** 로고를 누르면 가는 역할별 첫 화면. */
    homeHref: string;
    /** 로고 칸 아래의 내 가게 카드(사장님). 접으면 숨긴다. */
    storeCard?: ReactNode;
    /** 메뉴 아래 영역. 기본은 로그아웃 버튼만이지만, 운영자처럼 계정 표시를 함께 보여줄 때 커스텀한다. */
    bottomSlot: ReactNode;
    /** 메뉴 nav의 aria-label (예: "사장님 메뉴", "운영자 메뉴"). */
    navLabel: string;
    /** 메뉴 항목을 눌렀을 때 (모바일 서랍을 닫는 용도) */
    onNavigate?: () => void;
    /** 로고 옆에 추가로 놓을 요소. 모바일 서랍의 닫기 버튼에만 쓴다. */
    headerEnd?: ReactNode;
    /** 접기 버튼. 펼치면 로고 칸 오른쪽, 접으면 로고 칸 아래. 서랍에는 없다. */
    toggleSlot?: ReactNode;
}

/**
 * 역할 공용 사이드바·서랍 내용: 로고 칸, 내 가게 카드, 묶음별 메뉴, 접기 버튼·프로필 (D7).
 * 태블릿·PC 고정 사이드바(`AppSidebar`)와 모바일 서랍(`AppMobileDrawer`)이 이 컴포넌트 하나를 쓴다.
 * 접힘 여부는 `SidebarCollapsedContext`로 받는다(서랍은 항상 펼침).
 */
export function AppSidebarContent({
    menu,
    badges,
    pathname,
    homeHref,
    storeCard,
    bottomSlot,
    navLabel,
    onNavigate,
    headerEnd,
    toggleSlot,
}: AppSidebarContentProps) {
    const collapsed = useContext(SidebarCollapsedContext);

    return (
        <>
            <div
                className={`flex h-18 shrink-0 items-center border-b border-border-default bg-white ${
                    collapsed
                        ? "justify-center"
                        : headerEnd
                          ? "justify-between pr-3 pl-6"
                          : "px-6"
                }`}
            >
                <Link
                    href={homeHref}
                    aria-label="홈으로 이동"
                    onClick={onNavigate}
                    className={`flex items-center rounded-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${collapsed ? "size-12 justify-center" : "min-h-12"}`}
                >
                    {collapsed ? <Logo markOnly /> : <Logo size="sidebar" />}
                </Link>
                {headerEnd}
            </div>
            {/* 접고 펼쳐도 버튼이 다시 만들어지지 않아 포커스가 남도록 같은 자리에 그리고 위치만 바꾼다 */}
            {toggleSlot && (
                <div
                    className={
                        collapsed
                            ? "flex justify-center pt-2"
                            : "absolute top-3 right-2"
                    }
                >
                    {toggleSlot}
                </div>
            )}
            {!collapsed && storeCard}
            <nav
                aria-label={navLabel}
                className={`flex flex-col gap-1 ${collapsed ? "items-center pt-1" : "px-3 pt-4"}`}
            >
                {menu.map((item, index) => {
                    const active = isMenuActive(item, pathname);
                    const badge = badges?.[item.href]?.count ?? 0;
                    const groupStart = item.group !== menu[index - 1]?.group;
                    return (
                        <Fragment key={item.href}>
                            {groupStart &&
                                (collapsed
                                    ? index > 0 && (
                                          <span
                                              aria-hidden="true"
                                              className="my-1.5 h-px w-8 shrink-0 bg-border-default"
                                          />
                                      )
                                    : item.group && (
                                          <p
                                              className={`px-3 text-micro font-bold text-text-tertiary ${index > 0 ? "pt-3" : ""}`}
                                          >
                                              {item.group}
                                          </p>
                                      ))}
                            <Link
                                href={item.href}
                                aria-current={active ? "page" : undefined}
                                // 접으면 글자가 없어 이름을 직접 준다. 건수가 있으면 무슨 수인지 함께 읽는다
                                aria-label={
                                    badge > 0
                                        ? `${item.label}, ${badges?.[item.href]?.label}`
                                        : collapsed
                                          ? item.label
                                          : undefined
                                }
                                onClick={onNavigate}
                                className={`group relative flex shrink-0 items-center rounded-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
                                    collapsed
                                        ? "size-12 justify-center"
                                        : "min-h-12 gap-2.5 px-3 text-body-sm lg:text-body"
                                } ${
                                    active
                                        ? SIDEBAR_TONE.active
                                        : SIDEBAR_TONE.idle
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
                                    strokeLinejoin="round"
                                >
                                    {MENU_ICON_PATHS[item.icon].map((d) => (
                                        <path key={d} d={d} />
                                    ))}
                                </svg>
                                {collapsed ? (
                                    <>
                                        {badge > 0 && (
                                            <span
                                                aria-hidden="true"
                                                className={`absolute top-0.5 right-0.5 flex h-4.5 min-w-4.5 items-center justify-center rounded-full px-1 text-micro font-bold ${active ? "bg-white text-primary" : "bg-primary text-text-on-primary"}`}
                                            >
                                                {badge}
                                            </span>
                                        )}
                                        <RailTooltip label={item.label} />
                                    </>
                                ) : (
                                    <>
                                        <span className="flex-1">
                                            {item.label}
                                        </span>
                                        {badge > 0 && (
                                            <CountPill
                                                count={badge}
                                                highlight
                                                onPrimary={active}
                                            />
                                        )}
                                    </>
                                )}
                            </Link>
                        </Fragment>
                    );
                })}
            </nav>
            <div className="flex-1" />
            <div
                className={`flex flex-col gap-1 border-t border-border-default py-2 ${collapsed ? "items-center" : "px-3"}`}
            >
                {bottomSlot}
            </div>
        </>
    );
}
