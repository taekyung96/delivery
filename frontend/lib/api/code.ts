import { apiFetch } from "@/lib/api/client";
import type { CodeGroup, CodeItem } from "@/types/code";

/**
 * 코드 그룹의 코드 목록(사용 안 함 포함)을 표시 순서대로 가져온다 (ADR 0005). 비로그인도 호출할 수 있는 공개 API다.
 */
export function fetchCodes(groupCode: string): Promise<CodeItem[]> {
    return apiFetch<CodeItem[]>(
        `/api/codes/${encodeURIComponent(groupCode)}`,
        undefined,
        { redirectOnUnauthorized: false },
    );
}

const adminPath = (groupCode: string) =>
    `/api/admin/codes/${encodeURIComponent(groupCode)}`;

/** 운영자가 관리하는 코드 묶음 목록. */
export function fetchCodeGroups(): Promise<CodeGroup[]> {
    return apiFetch<CodeGroup[]>("/api/admin/codes");
}

export function createCode(
    groupCode: string,
    code: string,
    codeName: string,
): Promise<CodeItem> {
    return apiFetch<CodeItem>(adminPath(groupCode), {
        method: "POST",
        body: JSON.stringify({ code, codeName }),
    });
}

/** 이름이나 사용 여부를 바꾼다. */
export function updateCode(
    groupCode: string,
    code: string,
    change: { codeName?: string; use?: boolean },
): Promise<CodeItem> {
    return apiFetch<CodeItem>(
        `${adminPath(groupCode)}/${encodeURIComponent(code)}`,
        { method: "PATCH", body: JSON.stringify(change) },
    );
}

/** 묶음의 전체 순서를 저장한다. */
export function reorderCodes(
    groupCode: string,
    codes: string[],
): Promise<CodeItem[]> {
    return apiFetch<CodeItem[]>(`${adminPath(groupCode)}/order`, {
        method: "PUT",
        body: JSON.stringify({ codes }),
    });
}
