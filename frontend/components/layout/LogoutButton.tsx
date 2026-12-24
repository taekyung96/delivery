"use client";

import { Button } from "@/components/common/Button";
import { Spinner } from "@/components/common/Spinner";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { logout } from "@/lib/api/auth";
import { leaveWithoutAsking } from "@/lib/utils/leavePage";

export type LogoutButtonVariant = "button" | "link" | "menu" | "row";

interface LogoutButtonProps {
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
    /** "button"은 버튼형, "link"(밑줄)는 비밀번호 변경 화면, "menu"는 프로필 메뉴의 한 줄(아이콘 + 글자), "row"는 손님 내 정보의 큰 줄에서 쓴다. */
    variant?: LogoutButtonVariant;
    /** 로그인 화면으로 옮기기 직전에 할 일(이 탭에 남은 입력값 지우기 등) */
    onLogout?: () => void;
}

/**
 * 로그아웃 동작 공용 버튼. 로그아웃 요청이 실패해도 로그인 화면으로 하드 이동한다.
 */
export function LogoutButton({
    loginPath,
    variant = "button",
    onLogout,
}: LogoutButtonProps) {
    const { run, pending } = useAsyncAction();

    async function handleLogout() {
        await run(async () => {
            try {
                await logout();
            } catch {
                // 무시: 쿠키가 이미 지워졌거나 네트워크 오류여도 로그인 화면으로는 보낸다
            }
        });
        onLogout?.();
        // cacheComponents가 보존한 "로그아웃 중" 상태가 다음 로그인 화면에 남지 않도록 하드 이동한다
        leaveWithoutAsking(loginPath);
    }

    if (variant === "menu" || variant === "row") {
        return (
            <button
                type="button"
                data-leave=""
                onClick={handleLogout}
                disabled={pending}
                aria-busy={pending || undefined}
                className={`flex items-center text-left font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:opacity-50 ${variant === "menu" ? "min-h-12 gap-2.5 rounded-md px-3 text-body-sm text-text-button-secondary hover:bg-bg-muted" : "min-h-15 gap-3 text-body text-text-secondary"}`}
            >
                {pending ? (
                    <Spinner size="sm" />
                ) : (
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className={variant === "menu" ? "size-5" : "size-6"}
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="1.8"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    >
                        <path d="M9 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h3M15 16l4-4-4-4M19 12H9" />
                    </svg>
                )}
                로그아웃
            </button>
        );
    }

    if (variant === "link") {
        return (
            <button
                type="button"
                onClick={handleLogout}
                disabled={pending}
                aria-busy={pending || undefined}
                className="inline-flex min-h-11 items-center gap-2 px-3 text-left text-label text-text-secondary underline disabled:opacity-50"
            >
                {pending && <Spinner size="sm" />}
                로그아웃
            </button>
        );
    }

    return (
        <Button
            variant="secondary"
            size="medium"
            onClick={handleLogout}
            loading={pending}
        >
            로그아웃
        </Button>
    );
}
