"use client";

import { useEffect } from "react";
import { usePathname } from "next/navigation";
import { passwordPathFor } from "@/lib/constants/authRoutes";
import type { AuthUser } from "@/types/auth";

/**
 * 로그인한 사용자가 비밀번호를 먼저 바꿔야 하면(EXPIRED·INITIAL) 비밀번호 화면으로 하드 이동한다 (D3).
 * `(main)` 레이아웃(OwnerLayout·AdminLayout)에서만 쓴다 — 비밀번호 화면 자신은 이 제한을 받으면
 * 그 화면으로 다시 이동하는 꼴이 되므로, 로그인·역할만 보는 `useRoleGuard`를 그대로 쓴다.
 */
export function usePasswordChangeGuard(user: AuthUser | null): void {
    const pathname = usePathname();

    useEffect(() => {
        if (user?.passwordChangeReason) {
            window.location.replace(passwordPathFor(pathname));
        }
    }, [user, pathname]);
}
