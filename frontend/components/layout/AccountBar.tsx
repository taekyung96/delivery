"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { Button } from "@/components/common/Button";
import { logout } from "@/lib/api/auth";

interface AccountBarProps {
    nickname: string;
    /** 로그아웃 후 이동할 로그인 화면 */
    loginPath: string;
}

/**
 * 역할 화면 상단의 계정 표시와 로그아웃 버튼.
 */
export function AccountBar({ nickname, loginPath }: AccountBarProps) {
    const router = useRouter();
    const [pending, setPending] = useState(false);

    async function handleLogout() {
        setPending(true);
        try {
            await logout();
        } finally {
            router.replace(loginPath);
        }
    }

    return (
        <header className="flex items-center justify-between border-b border-border-default px-4 py-3">
            <span className="text-label text-text-secondary">{nickname}님</span>
            <Button
                variant="secondary"
                size="medium"
                onClick={handleLogout}
                disabled={pending}
            >
                {pending ? "로그아웃 중" : "로그아웃"}
            </Button>
        </header>
    );
}
