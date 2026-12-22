"use client";

import { RailTooltip } from "@/components/common/RailTooltip";
import {
    AppSidebarContent,
    SIDEBAR_TONE,
    type AppSidebarContentProps,
} from "@/components/layout/AppSidebarContent";
import {
    SidebarCollapsedContext,
    useSidebarCollapse,
} from "@/hooks/useSidebarCollapse";

/**
 * 역할 공용 태블릿·PC(768px 이상) 왼쪽 고정 사이드바. 접으면 폭 64px에 아이콘만 남는다.
 */
export function AppSidebar(
    props: Omit<
        AppSidebarContentProps,
        "toggleSlot" | "onNavigate" | "headerEnd"
    >,
) {
    const { collapsed, toggle } = useSidebarCollapse();
    const label = collapsed ? "메뉴 펼치기" : "메뉴 접기";

    const toggleButton = (
        <button
            type="button"
            aria-expanded={!collapsed}
            aria-label={label}
            onClick={toggle}
            className="group relative flex size-12 items-center justify-center rounded-md text-text-tertiary hover:bg-bg-muted focus-visible:outline-2 focus-visible:outline-primary"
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
                <rect x="3" y="4" width="18" height="16" rx="3" />
                <path
                    d={
                        collapsed
                            ? "M9 4v16M13.5 9.5l2.5 2.5-2.5 2.5"
                            : "M9 4v16M16 9.5L13.5 12l2.5 2.5"
                    }
                />
            </svg>
            <RailTooltip label={label} />
        </button>
    );

    return (
        <SidebarCollapsedContext value={collapsed}>
            {/* 펼친 폭: 태블릿 200px, PC 240px(1024~)·280px(1280~) (docs/design/screens.md) */}
            <aside
                className={`sticky top-0 z-20 hidden h-screen min-h-fit shrink-0 flex-col border-r border-border-default md:flex ${SIDEBAR_TONE.surface} ${collapsed ? "w-16" : "w-50 lg:w-60 xl:w-70"}`}
            >
                <AppSidebarContent {...props} toggleSlot={toggleButton} />
            </aside>
        </SidebarCollapsedContext>
    );
}
