"use client";

import { useEffect, useRef, type RefObject } from "react";
import { OwnerSidebarContent } from "@/components/layout/OwnerSidebarContent";

interface OwnerMobileDrawerProps {
    open: boolean;
    onClose: () => void;
    /** 닫힐 때 포커스를 돌려줄 메뉴 버튼 */
    menuButtonRef: RefObject<HTMLButtonElement | null>;
    userName: string;
    pathname: string;
    loginPath: string;
}

/**
 * 모바일(768px 미만) 서랍식 사이드바. 오버레이 클릭·Esc·메뉴 이동·경로 변경으로 닫힌다.
 * 열리면 닫기 버튼에 포커스를 주고, 닫히면 메뉴 버튼으로 포커스를 돌려준다.
 * 열려 있는 동안 배경(본문) 스크롤을 막는다.
 */
export function OwnerMobileDrawer({
    open,
    onClose,
    menuButtonRef,
    userName,
    pathname,
    loginPath,
}: OwnerMobileDrawerProps) {
    const closeButtonRef = useRef<HTMLButtonElement>(null);

    useEffect(() => {
        if (!open) {
            return;
        }
        closeButtonRef.current?.focus();

        // 서랍이 열려 있는 동안 배경(본문) 스크롤을 막는다
        const previousOverflow = document.body.style.overflow;
        document.body.style.overflow = "hidden";

        function handleKeyDown(event: KeyboardEvent) {
            if (event.key === "Escape") {
                onClose();
            }
        }
        document.addEventListener("keydown", handleKeyDown);

        // cleanup 실행 시점엔 ref가 바뀌어 있을 수 있어 지금 가리키는 버튼을 미리 담아 둔다
        const menuButton = menuButtonRef.current;
        return () => {
            document.body.style.overflow = previousOverflow;
            document.removeEventListener("keydown", handleKeyDown);
            menuButton?.focus();
        };
    }, [open, onClose, menuButtonRef]);

    if (!open) {
        return null;
    }

    return (
        <div className="md:hidden">
            <button
                type="button"
                aria-label="메뉴 닫기 배경"
                onClick={onClose}
                className="fixed inset-0 z-40 bg-overlay"
            />
            <div
                id="owner-mobile-drawer"
                role="dialog"
                aria-modal="true"
                aria-label="사장님 메뉴"
                className="fixed inset-y-0 left-0 z-50 flex w-70 flex-col gap-1 bg-bg-subtle px-3 pt-3 pb-5"
            >
                <OwnerSidebarContent
                    userName={userName}
                    pathname={pathname}
                    loginPath={loginPath}
                    onNavigate={onClose}
                    headerEnd={
                        <button
                            ref={closeButtonRef}
                            type="button"
                            onClick={onClose}
                            aria-label="메뉴 닫기"
                            className="flex size-11 shrink-0 items-center justify-center text-text-secondary"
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
                                <path d="M6 6l12 12M18 6L6 18" />
                            </svg>
                        </button>
                    }
                />
            </div>
        </div>
    );
}
