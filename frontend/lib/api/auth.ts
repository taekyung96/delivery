import { apiFetch } from "@/lib/api/client";
import type { AuthMember, LoginRequest } from "@/types/auth";

/**
 * 이메일 로그인. 성공하면 서버가 토큰 쿠키를 내려준다.
 */
export function login(request: LoginRequest): Promise<AuthMember> {
    return apiFetch<AuthMember>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/**
 * 로그아웃. 서버가 Refresh 토큰을 폐기하고 토큰 쿠키를 지운다.
 */
export function logout(): Promise<void> {
    return apiFetch<void>("/api/auth/logout", { method: "POST" });
}

/**
 * 로그인한 회원 정보. 로그인하지 않았으면 ApiError(UNAUTHORIZED).
 */
export function fetchMe(): Promise<AuthMember> {
    return apiFetch<AuthMember>("/api/auth/me");
}
