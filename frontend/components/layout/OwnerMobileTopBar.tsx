"use client";

import type { RefObject } from "react";

interface OwnerMobileTopBarProps {
    /** 현재 화면에 맞는 메뉴 라벨 */
    title: string;
    /** 서랍이 열려 있는지 (메뉴 버튼의 aria-expanded에 그대로 쓴다) */
    open: boolean;
    onMenuOpen: () => void;
    /** 서랍이 닫힐 때 포커스를 돌려받을 버튼 */
    menuButtonRef: RefObject<HTMLButtonElement | null>;
}

/**
 * 모바일(768px 미만) 위쪽 바. 왼쪽 ≡ 버튼으로 서랍을 열고, 가운데에 현재 화면 제목을 보여준다.
 */
export function OwnerMobileTopBar({
    title,
    open,
    onMenuOpen,
    menuButtonRef,
}: OwnerMobileTopBarProps) {
    return (
        <header className="flex h-14 shrink-0 items-center gap-1 border-b border-border-default bg-white px-2 md:hidden">
            <button
                ref={menuButtonRef}
                type="button"
                onClick={onMenuOpen}
                aria-label="메뉴 열기"
                aria-expanded={open}
                aria-controls="owner-mobile-drawer"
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
                >
                    <path d="M4 6h16M4 12h16M4 18h16" />
                </svg>
            </button>
            <h1 className="flex-1 text-subheading font-bold text-text-primary">
                {title}
            </h1>
            {/* 가게 영업 상태·새 주문 빨간 점은 가게·주문 API가 생기면 이 자리에 추가한다 */}
        </header>
    );
}
