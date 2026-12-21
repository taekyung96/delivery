import { apiFetch } from "@/lib/api/client";
import type { CodeItem } from "@/types/code";

/**
 * 코드 그룹의 사용 중인 코드 목록을 가져온다 (ADR 0005). 비로그인도 호출할 수 있는 공개 API다.
 */
export function fetchCodes(groupCode: string): Promise<CodeItem[]> {
    return apiFetch<CodeItem[]>(
        `/api/codes/${encodeURIComponent(groupCode)}`,
        undefined,
        { redirectOnUnauthorized: false },
    );
}
