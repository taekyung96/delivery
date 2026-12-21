"use client";

import { Button } from "@/components/common/Button";
import { Spinner } from "@/components/common/Spinner";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { logout } from "@/lib/api/auth";

export type LogoutButtonVariant = "button" | "text" | "link";

interface LogoutButtonProps {
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
    /** "button"은 운영자 상단 바, "text"는 사장님 사이드바, "link"(밑줄)는 비밀번호 변경 화면에서 쓴다. */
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

    if (variant === "text" || variant === "link") {
        return (
            <button
                type="button"
                onClick={handleLogout}
                disabled={pending}
                aria-busy={pending || undefined}
                className={`inline-flex min-h-11 items-center gap-2 px-3 text-left text-label text-text-secondary disabled:opacity-50 ${variant === "link" ? "underline" : ""}`}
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
