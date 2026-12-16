"use client";

import type { ReactNode } from "react";
import { AccountBar } from "@/components/layout/AccountBar";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

/**
 * 운영자 화면 공통 레이아웃. 위쪽 바(로고·계정·로그아웃) + 본문.
 * 로그인한 운영자만 볼 수 있다. 로그인 화면(/admin/login)은 이 레이아웃 밖에 있다.
 */
export function AdminLayout({ children }: { children: ReactNode }) {
    const { member } = useRoleGuard("ADMIN", LOGIN_PATH.ADMIN);

    if (!member) {
        return (
            <p role="status" className="p-6 text-body-sm text-text-secondary">
                로그인 상태를 확인하고 있어요
            </p>
        );
    }

    return (
        <div className="flex flex-1 flex-col">
            <AccountBar
                nickname={member.nickname}
                loginPath={LOGIN_PATH.ADMIN}
            />
            {children}
        </div>
    );
}
