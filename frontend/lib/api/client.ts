import type { ApiResponse } from "@/types/api";
import { loginPathFor } from "@/lib/constants/authRoutes";

/**
 * 백엔드가 내려준 에러를 감싸는 예외. code로 분기 처리할 수 있다.
 */
export class ApiError extends Error {
    code: string;

    constructor(code: string, message: string) {
        super(message);
        this.name = "ApiError";
        this.code = code;
    }
}

const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";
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
let refreshPromise: Promise<boolean> | null = null;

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

/**
 * CSRF 토큰 쿠키가 없으면 서버에서 받아 온 뒤 값을 돌려준다.
 */
async function ensureCsrfToken(): Promise<string | null> {
    const existing = readCookie(CSRF_COOKIE);
    if (existing) {
        return existing;
    }
    await fetch(`${baseUrl()}/api/auth/csrf`, { credentials: "include" });
    return readCookie(CSRF_COOKIE);
}

async function send(path: string, init?: RequestInit): Promise<Response> {
    const method = (init?.method ?? "GET").toUpperCase();
    const headers = new Headers(init?.headers);
    headers.set("Content-Type", "application/json");
    if (!SAFE_METHODS.has(method)) {
        const csrfToken = await ensureCsrfToken();
        if (csrfToken) {
            headers.set(CSRF_HEADER, csrfToken);
        }
    }
    return fetch(`${baseUrl()}${path}`, {
        ...init,
        method,
        headers,
        credentials: "include",
    });
}

function refreshOnce(): Promise<boolean> {
    refreshPromise ??= send("/api/auth/refresh", { method: "POST" })
        .then((response) => response.ok)
        .catch(() => false)
        .finally(() => {
            refreshPromise = null;
        });
    return refreshPromise;
}

async function parse<T>(response: Response): Promise<T> {
    let body: ApiResponse<T>;
    try {
        body = (await response.json()) as ApiResponse<T>;
    } catch {
        throw new ApiError("NETWORK_ERROR", "서버와 연결하지 못했어요");
    }
    if (!body.success) {
        throw new ApiError(
            body.error?.code ?? "UNKNOWN",
            body.error?.message ?? "요청에 실패했어요",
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
 * 백엔드 API를 호출하고 공통 응답(ApiResponse<T>)에서 data만 꺼내 반환한다.
 * 쿠키를 함께 보내고, 쓰기 요청에는 CSRF 헤더를 붙인다. 401이면 한 번 재발급한 뒤 원래 요청을 다시 보낸다 (ADR 0006).
 * 실패 응답이면 ApiError를 던진다.
 */
export async function apiFetch<T>(
    path: string,
    init?: RequestInit,
): Promise<T> {
    let response = await send(path, init);

    // CSRF 쿠키가 서버 토큰과 어긋났으면(예: 브라우저 재시작) 토큰을 새로 받아 한 번 다시 보낸다
    if (response.status === 403 && (await isCsrfInvalid(response))) {
        await fetch(`${baseUrl()}/api/auth/csrf`, { credentials: "include" });
        response = await send(path, init);
    }

    if (response.status === 401 && !NO_REFRESH_PATHS.includes(path)) {
        const refreshed = await refreshOnce();
        // 재발급이 실패해도 다른 탭이 먼저 재발급해 쿠키가 바뀌었을 수 있어 원래 요청을 한 번 더 보낸다 (쿠키는 탭끼리 공유)
        const retried = await send(path, init);
        if (refreshed || retried.status !== 401) {
            return parse<T>(retried);
        }
        redirectToLogin();
        return parse<T>(retried);
    }
    return parse<T>(response);
}

/**
 * 403 응답이 CSRF 토큰 불일치(CSRF_INVALID)인지 본문을 복제해 확인한다.
 */
async function isCsrfInvalid(response: Response): Promise<boolean> {
    try {
        const body = (await response.clone().json()) as ApiResponse<unknown>;
        return body.error?.code === "CSRF_INVALID";
    } catch {
        return false;
    }
}
