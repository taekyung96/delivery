"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { logout } from "@/lib/api/auth";

interface AccountBarProps {
    nickname: string;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
}

/**
 * 역할 화면 상단 바. 왼쪽에 로고, 오른쪽에 계정 표시와 로그아웃 버튼.
 */
export function AccountBar({ nickname, loginPath }: AccountBarProps) {
    const [pending, setPending] = useState(false);

    async function handleLogout() {
        setPending(true);
        try {
            await logout();
        } catch {
            // 무시: 쿠키가 이미 지워졌거나 네트워크 오류여도 로그인 화면으로는 보낸다
        }
        // cacheComponents가 보존한 "로그아웃 중" 상태가 다음 로그인 화면에 남지 않도록 하드 이동한다
        window.location.replace(loginPath);
    }

    return (
        <header className="flex items-center justify-between gap-4 border-b border-border-default bg-white px-4 py-3">
            <Logo size="small" />
            <div className="flex items-center gap-3">
                {/* 닉네임이 "사장님"처럼 "님"으로 끝날 수 있어 호칭을 덧붙이지 않는다 */}
                <span className="text-label text-text-secondary">
                    {nickname}
                </span>
                <Button
                    variant="secondary"
                    size="medium"
                    onClick={handleLogout}
                    disabled={pending}
                >
                    {pending ? "로그아웃 중" : "로그아웃"}
                </Button>
            </div>
        </header>
    );
}
