"use client";

import {
    useEffect,
    useId,
    useLayoutEffect,
    useRef,
    type ReactNode,
} from "react";

interface DialogProps {
    open: boolean;
    onClose: () => void;
    title: string;
    children: ReactNode;
    /** 요청 처리 중처럼 닫으면 안 될 때 true — Esc·배경 클릭으로 닫히지 않는다(닫기 버튼은 호출하는 쪽에서 막는다). */
    closeDisabled?: boolean;
    /**
     * 768px 미만에서 바텀시트 대신 화면 전체로 연다(뒤로가기 머리 줄). 내용은 스크롤 영역과 아래 버튼 줄을
     * 직접 나눠 그린다. action은 머리 줄 오른쪽 버튼이다.
     */
    mobileScreen?: { action?: ReactNode };
    /** 제목을 화면에 그리지 않고 이름으로만 쓴다 — 내용이 제목을 직접 그릴 때. */
    hideTitle?: boolean;
}

/**
 * 대화상자(디자인 시스템 컴포넌트, D8). 768px 이상은 가운데 대화상자, 미만은 아래에서 올라오는
 * 바텀시트로 같은 내용을 보여준다. 포커스를 가두고(Tab 순환), Esc로 닫히며, 닫히면 열기 전 포커스로 돌아간다.
 */
export function Dialog({
    open,
    onClose,
    title,
    children,
    closeDisabled = false,
    mobileScreen,
    hideTitle = false,
}: DialogProps) {
    const dialogRef = useRef<HTMLDivElement>(null);
    const titleId = useId();
    const previouslyFocused = useRef<HTMLElement | null>(null);
    // 부모가 렌더마다 새 onClose를 넘겨도 열림 처리(포커스 이동·스크롤 잠금)가 다시 돌지 않도록 최신 값만 기억한다
    const onCloseRef = useRef(onClose);
    const closeDisabledRef = useRef(closeDisabled);
    useLayoutEffect(() => {
        onCloseRef.current = onClose;
        closeDisabledRef.current = closeDisabled;
    }, [onClose, closeDisabled]);

    useEffect(() => {
        if (!open) {
            return;
        }
        previouslyFocused.current =
            document.activeElement as HTMLElement | null;
        // 처음 포커스를 받을 요소(data-autofocus)가 있으면 그쪽으로 준다
        (
            dialogRef.current?.querySelector<HTMLElement>("[data-autofocus]") ??
            dialogRef.current
        )?.focus();

        // 대화상자가 열려 있는 동안 배경(본문) 스크롤을 막는다
        const previousOverflow = document.body.style.overflow;
        document.body.style.overflow = "hidden";

        function handleKeyDown(event: KeyboardEvent) {
            if (event.key === "Escape") {
                if (!closeDisabledRef.current) {
                    onCloseRef.current();
                }
                return;
            }
            if (event.key !== "Tab" || !dialogRef.current) {
                return;
            }
            // 포커스 가두기 — 대화상자 안의 첫·마지막 요소 사이를 돈다
            const focusables = dialogRef.current.querySelectorAll<HTMLElement>(
                'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
            );
            if (focusables.length === 0) {
                return;
            }
            const first = focusables[0];
            const last = focusables[focusables.length - 1];
            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first.focus();
            }
        }
        document.addEventListener("keydown", handleKeyDown);

        const previouslyFocusedEl = previouslyFocused.current;
        return () => {
            document.body.style.overflow = previousOverflow;
            document.removeEventListener("keydown", handleKeyDown);
            previouslyFocusedEl?.focus();
        };
    }, [open]);

    if (!open) {
        return null;
    }

    return (
        <div className="fixed inset-0 z-50 flex items-end justify-center md:items-center">
            <button
                type="button"
                aria-label="닫기 배경"
                onClick={closeDisabled ? undefined : onClose}
                tabIndex={-1}
                className="fixed inset-0 bg-overlay"
            />
            <div
                ref={dialogRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby={titleId}
                tabIndex={-1}
                className={`relative flex w-full flex-col overflow-y-auto bg-white md:h-auto md:max-h-[90vh] md:w-120 md:max-w-[calc(100%-32px)] md:gap-4 md:rounded-3xl md:p-8 ${
                    mobileScreen
                        ? "h-full"
                        : "max-h-[90vh] gap-4 rounded-t-3xl p-6"
                } ${hideTitle ? "outline-none" : ""}`}
            >
                {mobileScreen ? (
                    <div className="flex h-14 shrink-0 items-center gap-1 border-b border-border-default px-2 md:h-auto md:border-0 md:px-0">
                        <button
                            type="button"
                            aria-label="뒤로"
                            onClick={onClose}
                            className="flex size-11 shrink-0 items-center justify-center text-text-primary md:hidden"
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
                        </button>
                        <h2
                            id={titleId}
                            className="flex-1 text-subheading font-bold text-text-primary md:text-title-3"
                        >
                            {title}
                        </h2>
                        <div className="md:hidden">{mobileScreen.action}</div>
                    </div>
                ) : (
                    <>
                        {/* 모바일 바텀시트 손잡이 */}
                        <div className="mx-auto -mt-2 h-1 w-10 shrink-0 rounded-full bg-border-strong md:hidden" />
                        <h2
                            id={titleId}
                            className={
                                hideTitle
                                    ? "sr-only"
                                    : "text-title-3 font-bold text-text-primary"
                            }
                        >
                            {title}
                        </h2>
                    </>
                )}
                {children}
            </div>
        </div>
    );
}
