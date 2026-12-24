/**
 * 백엔드 API 호출 공통 함수. 브라우저에서만 쓴다 — document.cookie로 CSRF 쿠키를 읽고,
 * 모듈 전역 변수로 진행 중인 재발급·CSRF 요청을 하나로 묶는다(탭 하나 안에서의 중복 호출 기준).
 * 서버 컴포넌트가 Spring을 직접 호출할 때 쓸, 요청 쿠키를 그대로 넘기는 함수는 별도로 추가한다(아직 없음).
 */
import type { ApiResponse } from "@/types/api";
import { loginPathFor, passwordPathFor } from "@/lib/constants/authRoutes";
import { IDLE_LOGIN_URL, rememberIdleNotice } from "@/lib/utils/idleLogout";
import { leaveWithoutAsking } from "@/lib/utils/leavePage";

/**
 * 백엔드가 내려준 에러를 감싸는 예외. code로 분기 처리할 수 있다.
 */
export class ApiError extends Error {
    code: string;
    /** 실패 횟수(failureCount)·잠금 해제 시각(lockedUntil)처럼 코드별로 달라지는 부가 정보. */
    details?: Record<string, unknown>;

    constructor(
        code: string,
        message: string,
        details?: Record<string, unknown>,
    ) {
        super(message);
        this.name = "ApiError";
        this.code = code;
        this.details = details;
    }
}

/** 화면에 보여줄 오류 문구. 서버가 준 문구가 없는 오류는 fallback을 쓴다. */
export function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";
const IDEMPOTENCY_HEADER = "Idempotency-Key";
const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);
/** 401이어도 재발급을 시도하지 않는 경로. 로그인·재발급 자체의 실패는 그대로 돌려준다. */
const NO_REFRESH_PATHS = [
    "/api/auth/login",
    "/api/auth/refresh",
    "/api/auth/logout",
];

/**
 * 진행 중인 재발급 요청. 여러 요청이 동시에 401을 받아도 재발급은 한 번만 보낸다.
 * 같은 Refresh 토큰을 두 번 보내면 서버가 재사용(탈취)으로 보고 모든 토큰을 폐기한다.
 */
let refreshPromise: Promise<RefreshResult> | null = null;

/** 재발급 결과. 실패하면 서버가 준 오류 코드를 담는다. */
interface RefreshResult {
    ok: boolean;
    code?: string;
}

/** 진행 중인 CSRF 토큰 요청. 여러 호출이 동시에 쿠키가 없다고 봐도 요청은 한 번만 보낸다. */
let csrfPromise: Promise<void> | null = null;

function baseUrl(): string {
    return process.env.NEXT_PUBLIC_API_BASE_URL ?? "";
}

function readCookie(name: string): string | null {
    if (typeof document === "undefined") {
        return null;
    }
    const prefix = `${name}=`;
    const found = document.cookie
        .split("; ")
        .find((item) => item.startsWith(prefix));
    return found ? decodeURIComponent(found.slice(prefix.length)) : null;
}

/** fetch 자체가 실패했을 때(네트워크 끊김 등) 던지는 공통 오류. 호출하는 쪽은 오류 모양을 하나만 보면 된다. */
function networkError(): ApiError {
    return new ApiError("NETWORK_ERROR", "서버와 연결하지 못했어요");
}

/**
 * CSRF 토큰 쿠키를 서버에서 새로 받는다. 여러 호출이 겹쳐도 요청은 한 번만 보낸다.
 */
function requestCsrfToken(): Promise<void> {
    csrfPromise ??= fetch(`${baseUrl()}/api/auth/csrf`, {
        credentials: "include",
    })
        .then(() => undefined)
        .catch(() => {
            throw networkError();
        })
        .finally(() => {
            csrfPromise = null;
        });
    return csrfPromise;
}

/**
 * CSRF 토큰 쿠키가 없으면 서버에서 받아 온 뒤 값을 돌려준다.
 */
async function ensureCsrfToken(): Promise<string | null> {
    const existing = readCookie(CSRF_COOKIE);
    if (existing) {
        return existing;
    }
    await requestCsrfToken();
    return readCookie(CSRF_COOKIE);
}

async function send(path: string, init?: RequestInit): Promise<Response> {
    const method = (init?.method ?? "GET").toUpperCase();
    const headers = new Headers(init?.headers);
    // FormData는 브라우저가 boundary를 담아 Content-Type을 직접 채워야 해서 덮어쓰지 않는다
    const isFormData = init?.body instanceof FormData;
    if (
        init?.body !== undefined &&
        !isFormData &&
        !headers.has("Content-Type")
    ) {
        headers.set("Content-Type", "application/json");
    }
    if (!SAFE_METHODS.has(method)) {
        const csrfToken = await ensureCsrfToken();
        if (csrfToken) {
            headers.set(CSRF_HEADER, csrfToken);
        }
    }
    try {
        return await fetch(`${baseUrl()}${path}`, {
            ...init,
            method,
            headers,
            credentials: "include",
        });
    } catch {
        throw networkError();
    }
}

/**
 * 요청을 보낸다. CSRF 쿠키가 서버 토큰과 어긋났으면(쿠키가 아직 없거나 다른 요청과 겹쳐 갱신 전에 보냈을 때)
 * 토큰을 새로 받아 한 번 다시 보낸다.
 */
async function sendWithCsrfRetry(
    path: string,
    init?: RequestInit,
): Promise<Response> {
    const response = await send(path, init);
    if (
        response.status === 403 &&
        (await errorCodeOf(response)) === "CSRF_INVALID"
    ) {
        await requestCsrfToken();
        return send(path, init);
    }
    return response;
}

function refreshOnce(): Promise<RefreshResult> {
    refreshPromise ??= sendWithCsrfRetry("/api/auth/refresh", {
        method: "POST",
    })
        .then(async (response) => ({
            ok: response.ok,
            code: response.ok ? undefined : await errorCodeOf(response),
        }))
        .catch(() => ({ ok: false, code: undefined }))
        .finally(() => {
            refreshPromise = null;
        });
    return refreshPromise;
}

/** 운영자 메뉴 권한이 없다는 응답을 받았을 때 window에 알리는 이벤트. */
export const MENU_FORBIDDEN_EVENT = "admin-menu-forbidden";
/** 허용하지 않은 IP라는 응답을 받았을 때 window에 알리는 이벤트. detail은 접속 IP다. */
export const IP_NOT_ALLOWED_EVENT = "admin-ip-not-allowed";

/** 허용하지 않은 IP 오류에 담긴 접속 IP. */
export function blockedIpOf(details?: Record<string, unknown>): string {
    return String(details?.clientIp ?? "");
}

async function parse<T>(response: Response): Promise<T> {
    let body: ApiResponse<T>;
    try {
        body = (await response.json()) as ApiResponse<T>;
    } catch {
        throw networkError();
    }
    if (!body.success) {
        const code = body.error?.code ?? "UNKNOWN";
        // 비밀번호를 먼저 바꿔야 하는 계정이 다른 API를 부르면(D3) 화면 이동만으로는 막을 수 없는 경우까지
        // 여기서 한 번에 막는다 — 어떤 apiFetch 호출이든 이 코드를 받으면 비밀번호 화면으로 보낸다.
        if (code === "PASSWORD_CHANGE_REQUIRED") {
            redirectToPasswordChange();
        }
        if (code === "MENU_FORBIDDEN" && typeof window !== "undefined") {
            window.dispatchEvent(new Event(MENU_FORBIDDEN_EVENT));
        }
        if (code === "IP_NOT_ALLOWED" && typeof window !== "undefined") {
            window.dispatchEvent(
                new CustomEvent(IP_NOT_ALLOWED_EVENT, {
                    detail: blockedIpOf(body.error?.details),
                }),
            );
        }
        throw new ApiError(
            code,
            body.error?.message ?? "요청에 실패했어요",
            body.error?.details,
        );
    }
    return body.data as T;
}

/** 재발급도 실패하면 현재 화면에 맞는 로그인 화면으로 보낸다. 이미 그 화면이면 이동하지 않는다. */
function redirectToLogin(): void {
    if (typeof window === "undefined") {
        return;
    }
    const target = loginPathFor(window.location.pathname);
    if (target !== window.location.pathname) {
        window.location.assign(target);
    }
}

/**
 * 자동 로그아웃. 로그아웃 요청이 실패해도 안내가 있는 로그인 화면으로 옮긴다.
 * 저장 확인 창(UnsavedGuard)에 막히지 않는다.
 */
export async function leaveForIdle(): Promise<void> {
    rememberIdleNotice();
    await apiFetch("/api/auth/logout", {
        method: "POST",
        signal: AbortSignal.timeout(5000),
    }).catch(() => {});
    leaveWithoutAsking(IDLE_LOGIN_URL);
}

/** 현재 화면에 맞는 비밀번호 변경 화면으로 보낸다. 이미 그 화면이면 이동하지 않는다. */
function redirectToPasswordChange(): void {
    if (typeof window === "undefined") {
        return;
    }
    const target = passwordPathFor(window.location.pathname);
    if (target !== window.location.pathname) {
        window.location.assign(target);
    }
}

/**
 * POST 요청에 멱등 키를 붙인다 (ADR 0021). apiFetch 호출 한 번에 키 하나 — 아래 자체 재전송(CSRF·401)도 같은 키를
 * 보내므로 서버가 같은 요청으로 알아보고 두 번 저장하지 않는다. 서버는 `@Idempotent` API에서만 이 헤더를 본다.
 */
function withIdempotencyKey(init?: RequestInit): RequestInit | undefined {
    if ((init?.method ?? "GET").toUpperCase() !== "POST") {
        return init;
    }
    const headers = new Headers(init?.headers);
    if (!headers.has(IDEMPOTENCY_HEADER)) {
        headers.set(IDEMPOTENCY_HEADER, crypto.randomUUID());
    }
    return { ...init, headers };
}

/**
 * 백엔드 API를 호출하고 공통 응답(ApiResponse<T>)에서 data만 꺼내 반환한다.
 * 쿠키를 함께 보내고, 쓰기 요청에는 CSRF 헤더를 붙인다. 401이면 한 번 재발급한 뒤 원래 요청을 다시 보낸다 (ADR 0006).
 * 실패 응답이면 ApiError를 던진다.
 *
 * @param options.redirectOnUnauthorized 재발급까지 실패했을 때 로그인 화면으로 보낼지 여부. 기본 true.
 *   `RoleGuardLayout`처럼 호출하는 쪽이 이미 로그인 여부로 리다이렉트를 하면 false로 중복 이동을 막는다(`fetchMe`가 그 예).
 */
export async function apiFetch<T>(
    path: string,
    init?: RequestInit,
    options?: { redirectOnUnauthorized?: boolean },
): Promise<T> {
    return parse<T>(await request(path, init, options));
}

/** 파일 내려받기 API를 호출한다. 실패 응답(ApiResponse)이면 ApiError를 던진다. */
export async function apiBlob(path: string): Promise<Blob> {
    const response = await request(path);
    if (!response.ok) {
        await parse(response);
        throw networkError();
    }
    return response.blob();
}

/** 요청을 보내고 CSRF 불일치·401은 한 번 다시 시도한 응답을 돌려준다. */
async function request(
    path: string,
    init?: RequestInit,
    options?: { redirectOnUnauthorized?: boolean },
): Promise<Response> {
    const redirectOnUnauthorized = options?.redirectOnUnauthorized ?? true;
    init = withIdempotencyKey(init);
    const response = await sendWithCsrfRetry(path, init);

    // 2차 인증 오류(OTP_*)의 401은 로그인 만료가 아니다 — 다시 보내면 실패 횟수가 두 번 쌓인다
    if (
        response.status === 401 &&
        !NO_REFRESH_PATHS.includes(path) &&
        !(await errorCodeOf(response))?.startsWith("OTP_")
    ) {
        const refreshed = await refreshOnce();
        // 재발급이 실패해도 다른 탭이 먼저 재발급해 쿠키가 바뀌었을 수 있어 원래 요청을 한 번 더 보낸다 (쿠키는 탭끼리 공유)
        const retried = await send(path, init);
        if (refreshed.ok || retried.status !== 401) {
            return retried;
        }
        const { pathname } = window.location;
        if (
            refreshed.code === "SESSION_IDLE" &&
            pathname.startsWith("/admin") &&
            pathname !== loginPathFor(pathname)
        ) {
            await leaveForIdle();
            // 화면이 옮겨 가는 동안 호출한 쪽이 다른 로그인 화면으로 보내지 않게 끝내지 않는다
            return new Promise<Response>(() => {});
        }
        if (redirectOnUnauthorized) {
            redirectToLogin();
        }
        return retried;
    }
    return response;
}

/** 응답 본문을 복제해 오류 코드를 읽는다. 읽을 수 없으면 undefined. */
async function errorCodeOf(response: Response): Promise<string | undefined> {
    try {
        const body = (await response.clone().json()) as ApiResponse<unknown>;
        return body.error?.code;
    } catch {
        return undefined;
    }
}
