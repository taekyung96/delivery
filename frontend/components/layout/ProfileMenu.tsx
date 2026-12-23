"use client";

import {
    useContext,
    useEffect,
    useRef,
    useState,
    type KeyboardEvent,
    type ReactNode,
} from "react";
import { RailTooltip } from "@/components/common/RailTooltip";
import { LogoutButton } from "@/components/layout/LogoutButton";
import { SidebarCollapsedContext } from "@/hooks/useSidebarCollapse";

/** 메뉴 위에 뜬 확인 창 안인지. 메뉴를 담은 모바일 서랍은 해당하지 않는다. */
function isInDialogAbove(target: EventTarget, menu: HTMLElement): boolean {
    const dialog = (target as Element).closest?.('[aria-modal="true"]');
    return Boolean(dialog) && !dialog?.contains(menu);
}

interface ProfileMenuProps {
    userName: string;
    /** 이름 아래 한 줄 (예: 영업 상태, "운영자 계정"). */
    status: ReactNode;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
    /** 가게 영업 여부. 접힌 메뉴에서 상태 점으로 보여준다. 가게가 없으면 비운다. */
    storeOpen?: boolean;
    /** 메뉴에서 로그아웃 위에 놓을 내용. close는 메뉴를 닫는 함수다. */
    children?: (close: () => void) => ReactNode;
}

/**
 * 사이드바·모바일 서랍 맨 아래의 프로필 줄. 누르면 위로 메뉴가 열려 로그아웃 등을 한다.
 * 바깥을 누르거나 Esc를 누르거나 포커스가 밖으로 나가면 닫힌다. 위에 뜬 확인 창(저장하지 않고 나가기)에서는 닫히지 않는다.
 */
export function ProfileMenu({
    userName,
    status,
    loginPath,
    storeOpen,
    children,
}: ProfileMenuProps) {
    const collapsed = useContext(SidebarCollapsedContext);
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
            const root = rootRef.current;
            if (
                root &&
                !root.contains(event.target as Node) &&
                !isInDialogAbove(event.target as Element, root)
            ) {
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
                    !event.currentTarget.contains(event.relatedTarget) &&
                    !isInDialogAbove(event.relatedTarget, event.currentTarget)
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
                aria-label={
                    collapsed
                        ? `${userName} 계정 메뉴${storeOpen === undefined ? "" : `, ${storeOpen ? "영업 중" : "준비 중"}`}`
                        : undefined
                }
                onClick={() => setOpen((prev) => !prev)}
                className={`group relative flex min-h-14 items-center rounded-md py-1.5 text-left ${collapsed ? "w-12 justify-center" : "w-full gap-2.5 px-2.5"} hover:bg-bg-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${open ? "bg-bg-muted" : ""}`}
            >
                <span
                    aria-hidden="true"
                    className={`relative flex size-9 shrink-0 items-center justify-center rounded-full text-body-sm font-bold text-primary ${open ? "bg-white" : "bg-primary-subtle"}`}
                >
                    {userName.trim().charAt(0)}
                    {collapsed && storeOpen !== undefined && (
                        <span
                            className={`absolute -right-px -bottom-px size-3 rounded-full border-2 border-white ${storeOpen ? "bg-primary" : "bg-text-tertiary"}`}
                        />
                    )}
                </span>
                {collapsed ? (
                    !open && <RailTooltip label={userName} />
                ) : (
                    <>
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
                    </>
                )}
            </button>
        </div>
    );
}
