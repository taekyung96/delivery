import type { ApiResponse } from "@/types/api";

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

/**
 * 백엔드 API를 호출하고 공통 응답(ApiResponse<T>)에서 data만 꺼내 반환한다.
 * 실패 응답이면 ApiError를 던진다.
 *
 * ADR 0006: 401 응답 시 /api/auth/refresh로 재발급을 시도한 뒤 재요청하는 로직은
 * 아직 없다. 로그인 기능을 만들 때 추가한다.
 */
export async function apiFetch<T>(
    path: string,
    init?: RequestInit,
): Promise<T> {
    const baseUrl = process.env.NEXT_PUBLIC_API_BASE_URL ?? "";

    const response = await fetch(`${baseUrl}${path}`, {
        ...init,
        credentials: "include",
        headers: {
            "Content-Type": "application/json",
            ...init?.headers,
        },
    });

    const body = (await response.json()) as ApiResponse<T>;

    if (!body.success) {
        throw new ApiError(
            body.error?.code ?? "UNKNOWN",
            body.error?.message ?? "요청에 실패했어요",
        );
    }

    return body.data as T;
}
