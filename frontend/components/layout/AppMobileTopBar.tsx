"use client";

import Link from "next/link";
import type { ReactNode, RefObject } from "react";
import { useMobileTopBarConfig } from "@/components/layout/MobileTopBarContext";

interface AppMobileTopBarProps {
    /** 현재 화면에 맞는 메뉴 라벨(기본값). 화면이 `useMobileTopBar`로 title을 등록하면 그 값이 우선한다. */
    title: ReactNode;
    /** 서랍이 열려 있는지 (메뉴 버튼의 aria-expanded에 그대로 쓴다) */
    open: boolean;
    onMenuOpen: () => void;
    /** 서랍이 닫힐 때 포커스를 돌려받을 버튼 */
    menuButtonRef: RefObject<HTMLButtonElement | null>;
    /** 서랍 dialog의 id(`AppMobileDrawer`의 id와 맞춘다) */
    drawerId: string;
    /** 메뉴 버튼에 빨간 점으로 알릴 내용(예: "새 주문 2건"). 없으면 점을 그리지 않는다. */
    alert?: string;
}

/**
 * 역할 공용 모바일(768px 미만) 위쪽 바 (D7). 기본은 왼쪽 ≡ 버튼으로 서랍을 열고 가운데에 현재
 * 화면 제목을 보여준다. 화면이 `useMobileTopBar`로 `backHref`를 등록하면 ≡ 대신 "뒤로" 화살표를,
 * `action`을 등록하면 오른쪽에 버튼을 보여준다(예: 사장님 상세의 뒤로가기, 목록의 "등록").
 */
export function AppMobileTopBar({
    title,
    open,
    onMenuOpen,
    menuButtonRef,
    drawerId,
    alert,
}: AppMobileTopBarProps) {
    const config = useMobileTopBarConfig();
    const resolvedTitle = config?.title ?? title;

    return (
        <header className="flex h-14 shrink-0 items-center gap-1 border-b border-border-default bg-white px-2 md:hidden">
            {config?.backHref ? (
                <Link
                    href={config.backHref}
                    aria-label="뒤로"
                    className="flex size-11 shrink-0 items-center justify-center text-text-primary"
                >
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-6"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    >
                        <path d="M15 5l-7 7 7 7" />
                    </svg>
                </Link>
            ) : (
                <button
                    ref={menuButtonRef}
                    type="button"
                    onClick={onMenuOpen}
                    aria-label={alert ? `메뉴 열기, ${alert}` : "메뉴 열기"}
                    aria-expanded={open}
                    aria-controls={drawerId}
                    className="relative flex size-11 shrink-0 items-center justify-center text-text-primary"
                >
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-6"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        strokeLinecap="round"
                    >
                        <path d="M4 6h16M4 12h16M4 18h16" />
                    </svg>
                    {alert && (
                        <span className="absolute top-2 right-2 size-2.5 rounded-full border-2 border-white bg-danger" />
                    )}
                </button>
            )}
            <h1 className="flex flex-1 items-center gap-2 text-subheading font-bold text-text-primary">
                {resolvedTitle}
            </h1>
            {config?.action}
        </header>
    );
}
