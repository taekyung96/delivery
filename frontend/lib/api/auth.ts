import { apiFetch } from "@/lib/api/client";
import type {
    AuthUser,
    LoginRequest,
    PasswordChangeRequest,
    PasswordSetupInfo,
    PasswordSetupRequest,
    PasswordSetupResult,
} from "@/types/auth";

/**
 * 이메일 로그인. 성공하면 서버가 토큰 쿠키를 내려준다.
 */
export function login(request: LoginRequest): Promise<AuthUser> {
    return apiFetch<AuthUser>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/**
 * 로그인한 회원의 비밀번호 변경. 성공하면 서버가 새 토큰 쿠키를 내려준다(다른 기기 세션은 폐기된다).
 */
export function changePassword(
    request: PasswordChangeRequest,
): Promise<AuthUser> {
    return apiFetch<AuthUser>("/api/auth/password", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/**
 * 비밀번호 설정 링크 확인. 로그인하지 않아도 부를 수 있는 공개 API라 401이어도 로그인 화면으로 보내지 않는다.
 */
export function fetchPasswordSetupInfo(
    token: string,
): Promise<PasswordSetupInfo> {
    return apiFetch<PasswordSetupInfo>(
        `/api/auth/password-setup/${encodeURIComponent(token)}`,
        undefined,
        { redirectOnUnauthorized: false },
    );
}

/**
 * 비밀번호 설정. 로그인시키지 않으므로 호출하는 쪽이 로그인 화면으로 안내한다.
 */
export function completePasswordSetup(
    request: PasswordSetupRequest,
): Promise<PasswordSetupResult> {
    return apiFetch<PasswordSetupResult>(
        "/api/auth/password-setup",
        {
            method: "POST",
            body: JSON.stringify(request),
        },
        { redirectOnUnauthorized: false },
    );
}

/**
 * 로그아웃. 서버가 Refresh 토큰을 폐기하고 토큰 쿠키를 지운다.
 */
export function logout(): Promise<void> {
    return apiFetch<void>("/api/auth/logout", { method: "POST" });
}

/**
 * 로그인한 사용자 정보. 로그인하지 않았으면 ApiError(UNAUTHORIZED).
 * 로그인 화면 이동은 호출하는 쪽(RoleGuardLayout)이 맡으므로 재발급 실패 시 강제 이동을 하지 않는다.
 */
export function fetchMe(): Promise<AuthUser> {
    return apiFetch<AuthUser>("/api/auth/me", undefined, {
        redirectOnUnauthorized: false,
    });
}
