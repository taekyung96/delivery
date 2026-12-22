import { apiFetch } from "@/lib/api/client";
import type {
    AuthUser,
    LoginRequest,
    LoginResponse,
    OtpConfirmResult,
    OtpSetup,
    PasswordChangeRequest,
    PasswordSetupInfo,
    PasswordSetupRequest,
    PasswordSetupResult,
} from "@/types/auth";

/**
 * 이메일 로그인. 성공하면 서버가 토큰 쿠키를 내려준다. 2차 인증이 필요하면 otpStep만 온다.
 */
export function login(request: LoginRequest): Promise<LoginResponse> {
    return apiFetch<LoginResponse>("/api/auth/login", {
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

/** 운영자가 화면을 사용했음을 알리고 자동 로그아웃 기준 시간을 받는다. */
export function postActivity(): Promise<{ idleMinutes: number }> {
    return apiFetch("/api/auth/activity", { method: "POST" });
}

function postOtp<T>(path: string, body?: object): Promise<T> {
    return apiFetch<T>(path, {
        method: "POST",
        body: body && JSON.stringify(body),
    });
}

/** 인증 앱 코드로 로그인을 마친다. */
export function verifyOtp(code: string): Promise<LoginResponse> {
    return postOtp("/api/auth/otp/verify", { code });
}

/** 복구 코드 확인. 통과하면 인증 앱을 새로 연결해야 로그인된다. */
export function recoverOtp(recoveryCode: string): Promise<LoginResponse> {
    return postOtp("/api/auth/otp/recovery", { recoveryCode });
}

/** 로그인 중 인증 앱 연결 준비. */
export function setupLoginOtp(): Promise<OtpSetup> {
    return postOtp("/api/auth/otp/setup");
}

/** 로그인 중 인증 앱 연결 완료. 성공하면 서버가 토큰 쿠키를 내려준다. */
export function confirmLoginOtp(code: string): Promise<OtpConfirmResult> {
    return postOtp("/api/auth/otp/setup/confirm", { code });
}

/** 로그인한 운영자의 인증 앱 연결 여부. */
export function fetchMyOtp(): Promise<{ registered: boolean }> {
    return apiFetch("/api/admin/otp");
}

/** 로그인한 운영자의 인증 앱 연결 준비. */
export function setupMyOtp(): Promise<OtpSetup> {
    return postOtp("/api/admin/otp/setup");
}

/** 로그인한 운영자의 인증 앱 연결 완료. */
export function confirmMyOtp(code: string): Promise<OtpConfirmResult> {
    return postOtp("/api/admin/otp/confirm", { code });
}
