import { apiFetch } from "@/lib/api/client";
import type {
    OwnerDetail,
    OwnerListResult,
    OwnerPasswordSetupLinkResult,
    OwnerRegisterRequest,
    OwnerStatus,
} from "@/types/adminOwner";

/**
 * 사장님 목록을 가져온다 (D1·D2·D6). status 없으면 전체, q 없으면 검색 없이 전체.
 */
export function fetchOwners(params: {
    status?: OwnerStatus;
    q?: string;
    page?: number;
}): Promise<OwnerListResult> {
    const search = new URLSearchParams();
    if (params.status) {
        search.set("status", params.status);
    }
    if (params.q) {
        search.set("q", params.q);
    }
    search.set("page", String(params.page ?? 0));
    return apiFetch<OwnerListResult>(`/api/admin/owners?${search.toString()}`);
}

/**
 * 사장님 상세를 가져온다. 가게 요약·최근 로그인 기록을 함께 받는다.
 */
export function fetchOwnerDetail(userId: number): Promise<OwnerDetail> {
    return apiFetch<OwnerDetail>(`/api/admin/owners/${userId}`);
}

/**
 * 사장님 계정을 비밀번호 없이 등록하고 설정 링크 메일을 보낸다 (D4·D9).
 */
export function registerOwner(
    request: OwnerRegisterRequest,
): Promise<OwnerPasswordSetupLinkResult> {
    return apiFetch<OwnerPasswordSetupLinkResult>("/api/admin/owners", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/**
 * 비밀번호 설정 링크를 다시 보낸다(사장님용 "비밀번호를 잊으셨나요?" 대체, D4). 이전 링크는 무효화된다.
 */
export function reissuePasswordSetupLink(
    userId: number,
): Promise<OwnerPasswordSetupLinkResult> {
    return apiFetch<OwnerPasswordSetupLinkResult>(
        `/api/admin/owners/${userId}/password-setup-link`,
        { method: "POST" },
    );
}

/**
 * 사장님 계정을 정지한다 (A1). 즉시 로그아웃되고 다시 로그인할 수 없다.
 */
export function suspendOwner(userId: number): Promise<void> {
    return apiFetch<void>(`/api/admin/users/${userId}/suspend`, {
        method: "POST",
    });
}

/**
 * 사장님 계정 정지를 해제한다.
 */
export function activateOwner(userId: number): Promise<void> {
    return apiFetch<void>(`/api/admin/users/${userId}/activate`, {
        method: "POST",
    });
}
