"use client";

import {
    useEffect,
    useRef,
    useState,
    type KeyboardEvent,
    type ReactNode,
} from "react";
import { LogoutButton } from "@/components/layout/LogoutButton";

interface ProfileMenuProps {
    userName: string;
    /** 이름 아래 한 줄 (예: 영업 상태, "운영자 계정"). */
    status: ReactNode;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
    /** 메뉴에서 로그아웃 위에 놓을 내용. close는 메뉴를 닫는 함수다. */
    children?: (close: () => void) => ReactNode;
}

/**
 * 사이드바·모바일 서랍 맨 아래의 프로필 줄. 누르면 위로 메뉴가 열려 로그아웃 등을 한다.
 * 바깥을 누르거나 Esc를 누르거나 포커스가 밖으로 나가면 닫힌다.
 */
export function ProfileMenu({
    userName,
    status,
    loginPath,
    children,
}: ProfileMenuProps) {
    const [open, setOpen] = useState(false);
    const rootRef = useRef<HTMLDivElement>(null);
    const panelRef = useRef<HTMLDivElement>(null);
    const triggerRef = useRef<HTMLButtonElement>(null);

    useEffect(() => {
        if (!open) {
            return;
        }
        panelRef.current?.focus();
        function handlePointerDown(event: PointerEvent) {
            if (!rootRef.current?.contains(event.target as Node)) {
                setOpen(false);
            }
        }
        document.addEventListener("pointerdown", handlePointerDown);
        return () =>
            document.removeEventListener("pointerdown", handlePointerDown);
    }, [open]);

    function handleKeyDown(event: KeyboardEvent) {
        if (event.key === "Escape" && open) {
            // 모바일 서랍도 document에서 Esc를 듣는다 — 메뉴만 닫히고 서랍은 남도록 여기서 멈춘다
            event.nativeEvent.stopImmediatePropagation();
            setOpen(false);
            triggerRef.current?.focus();
        }
    }

    return (
        <div
            ref={rootRef}
            className="relative"
            onKeyDown={handleKeyDown}
            onBlur={(event) => {
                if (
                    event.relatedTarget &&
                    !event.currentTarget.contains(event.relatedTarget)
                ) {
                    setOpen(false);
                }
            }}
        >
            {open && (
                <div
                    ref={panelRef}
                    role="dialog"
                    aria-label="계정 메뉴"
                    tabIndex={-1}
                    className="absolute bottom-full left-0 z-30 mb-2 flex w-64 flex-col rounded-lg border border-border-default bg-white p-2 shadow-lg outline-none"
                >
                    {children && (
                        <>
                            {children(() => setOpen(false))}
                            <div className="mx-3 my-1.5 h-px bg-border-default" />
                        </>
                    )}
                    <LogoutButton variant="menu" loginPath={loginPath} />
                </div>
            )}
            <button
                ref={triggerRef}
                type="button"
                aria-haspopup="dialog"
                aria-expanded={open}
                onClick={() => setOpen((prev) => !prev)}
                className={`flex min-h-14 w-full items-center gap-2.5 rounded-md px-2.5 py-2 text-left hover:bg-bg-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${open ? "bg-bg-muted" : ""}`}
            >
                <span
                    aria-hidden="true"
                    className={`flex size-9 shrink-0 items-center justify-center rounded-full text-body-sm font-bold text-primary ${open ? "bg-white" : "bg-primary-subtle"}`}
                >
                    {userName.trim().charAt(0)}
                </span>
                <span className="flex min-w-0 flex-1 flex-col">
                    <strong className="truncate text-body-sm font-bold text-text-primary">
                        {userName}
                    </strong>
                    <span className="text-caption text-text-tertiary">
                        {status}
                    </span>
                </span>
                <svg
                    viewBox="0 0 24 24"
                    aria-hidden="true"
                    className="size-4 shrink-0 text-text-tertiary"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                >
                    <path d="M8 9l4-4 4 4M8 15l4 4 4-4" />
                </svg>
            </button>
        </div>
    );
}
