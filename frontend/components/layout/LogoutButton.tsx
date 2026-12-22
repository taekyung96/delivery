"use client";

import { Button } from "@/components/common/Button";
import { Spinner } from "@/components/common/Spinner";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { logout } from "@/lib/api/auth";

export type LogoutButtonVariant = "button" | "text" | "link" | "icon";

interface LogoutButtonProps {
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
    /** "button"은 버튼형, "text"는 사장님 사이드바 카드("변경"과 같은 모양), "link"는 비밀번호 변경 화면, "icon"은 운영자 계정 카드(아이콘만, 이름은 aria-label)에서 쓴다. */
    variant?: LogoutButtonVariant;
}

/**
 * 로그아웃 동작 공용 버튼. 로그아웃 요청이 실패해도 로그인 화면으로 하드 이동한다.
 */
export function LogoutButton({
    loginPath,
    variant = "button",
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
        // cacheComponents가 보존한 "로그아웃 중" 상태가 다음 로그인 화면에 남지 않도록 하드 이동한다
        window.location.replace(loginPath);
    }

    if (variant === "icon") {
        return (
            <button
                type="button"
                onClick={handleLogout}
                disabled={pending}
                aria-busy={pending || undefined}
                aria-label="로그아웃"
                title="로그아웃"
                className="flex size-10 shrink-0 items-center justify-center rounded-md bg-bg-muted text-text-secondary hover:bg-border-default hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:opacity-50"
            >
                {pending ? (
                    <Spinner size="sm" />
                ) : (
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-5"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="1.8"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    >
                        <path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3M10 16l-4-4 4-4M6 12h10" />
                    </svg>
                )}
            </button>
        );
    }

    if (variant === "text" || variant === "link") {
        return (
            <button
                type="button"
                onClick={handleLogout}
                disabled={pending}
                aria-busy={pending || undefined}
                className={`inline-flex min-h-11 shrink-0 items-center gap-2 text-text-secondary underline disabled:opacity-50 ${variant === "text" ? "text-caption" : "px-3 text-left text-label"}`}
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
