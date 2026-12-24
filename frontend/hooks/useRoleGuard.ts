"use client";

import { useEffect } from "react";
import { useAuth } from "@/hooks/useAuth";
import type { AuthUser, UserRole } from "@/types/auth";

/**
 * useRoleGuard가 돌려주는 상태. user는 허용된 역할로 로그인했을 때만 값이 있다.
 */
export interface RoleGuardState {
    user: AuthUser | null;
}

/**
 * 로그인 여부·역할에 따른 화면 접근 제한을 이 훅 한 곳에서 처리한다.
 * 비로그인이거나 다른 역할이면 로그인 화면으로 하드 이동한다.
 * 실제 권한 검사는 Spring이 API마다 한다. 이 제한은 사용 편의용이다.
 */
export function useRoleGuard(
    allowedRole: UserRole,
    loginPath: string,
    /** 로그인 화면으로 옮기기 직전에 할 일(돌아올 경로 저장 등). 렌더마다 바뀌지 않는 함수를 넘긴다. */
    onLeave?: () => void,
): RoleGuardState {
    const { user, loading } = useAuth();
    const allowed = user?.userRole === allowedRole;

    useEffect(() => {
        if (!loading && !allowed) {
            // cacheComponents가 숨겨 둔(Activity) 이전 화면의 상태를 지우도록 하드 이동으로 보낸다
            onLeave?.();
            window.location.replace(loginPath);
        }
    }, [loading, allowed, loginPath, onLeave]);

    return { user: allowed ? user : null };
}
