"use client";

import { useEffect, type ReactNode } from "react";
import { AccountBar } from "@/components/layout/AccountBar";
import { useAuth } from "@/hooks/useAuth";
import type { MemberRole } from "@/types/auth";

interface RoleGuardLayoutProps {
    allowedRole: MemberRole;
    /** 로그인하지 않았거나 다른 역할일 때 보낼 로그인 화면 */
    loginPath: string;
    children: ReactNode;
}

/**
 * 역할 화면 공용 레이아웃. 허용된 역할만 내용을 보여 주고, 아니면 로그인 화면으로 보낸다.
 * 실제 권한 검사는 Spring이 API마다 한다. 이 제한은 사용 편의용이다.
 */
export function RoleGuardLayout({
    allowedRole,
    loginPath,
    children,
}: RoleGuardLayoutProps) {
    const { member, loading } = useAuth();
    const allowed = member?.role === allowedRole;

    useEffect(() => {
        if (!loading && !allowed) {
            // cacheComponents가 숨겨 둔(Activity) 이전 화면의 상태를 지우도록 하드 이동으로 보낸다
            window.location.replace(loginPath);
        }
    }, [loading, allowed, loginPath]);

    if (!member || !allowed) {
        return (
            <p role="status" className="p-6 text-body-sm text-text-secondary">
                로그인 상태를 확인하고 있어요
            </p>
        );
    }

    return (
        <div className="flex flex-1 flex-col">
            <AccountBar nickname={member.nickname} loginPath={loginPath} />
            {children}
        </div>
    );
}
