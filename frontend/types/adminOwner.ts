/**
 * 운영자 화면에 보여주는 사장님 계정 상태. backend OwnerStatus와 짝을 이룬다 (D1).
 */
export type OwnerStatus = "ACTIVE" | "PENDING" | "SUSPENDED";

/**
 * 사장님 목록 1건. backend OwnerListItemResponseVo와 짝을 이룬다. 이메일은 가려서 받는다(D3).
 */
export interface OwnerListItem {
    userId: number;
    userName: string;
    maskedEmail: string;
    storeName: string | null;
    ownerStatus: OwnerStatus;
    lastLoginAt: string | null;
    createdAt: string;
}

/**
 * 상태별 사장님 수. backend OwnerStatusCountsVo와 짝을 이룬다 — 검색어만 반영하고 상태 필터는 무시한다 (D6).
 */
export interface OwnerStatusCounts {
    all: number;
    active: number;
    pending: number;
    suspended: number;
}

/**
 * 사장님 목록 조회 응답. backend OwnerListResponseVo와 짝을 이룬다.
 */
export interface OwnerListResult {
    items: OwnerListItem[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: OwnerStatusCounts;
}

/**
 * 사장님 상세의 가게 요약. backend OwnerStoreSummaryVo와 짝을 이룬다. 가게가 없으면 전체가 null.
 */
export interface OwnerStoreSummary {
    storeName: string;
    categoryCodes: string[];
    open: boolean;
    minOrderAmount: number;
    deliveryFee: number;
}

/**
 * 사장님 상세의 최근 로그인 기록 1건. backend OwnerLoginAttemptResponseVo와 짝을 이룬다. IP는 가려서 받는다(D4).
 */
export interface OwnerLoginAttempt {
    loginAt: string;
    success: boolean;
    failureReason: string | null;
    maskedIp: string;
}

/**
 * 사장님 상세 조회 응답. backend OwnerDetailResponseVo와 짝을 이룬다.
 */
export interface OwnerDetail {
    userId: number;
    userName: string;
    userEmail: string;
    ownerStatus: OwnerStatus;
    createdAt: string;
    passwordChangedAt: string | null;
    lastLoginAt: string | null;
    store: OwnerStoreSummary | null;
    recentLogins: OwnerLoginAttempt[];
}

/**
 * 사장님 등록 요청. backend OwnerRegisterRequestVo와 짝을 이룬다.
 */
export interface OwnerRegisterRequest {
    email: string;
    userName: string;
}

/**
 * 사장님 등록·비밀번호 설정 링크 재발송 응답. backend OwnerPasswordSetupLinkResponseVo와 짝을 이룬다.
 */
export interface OwnerPasswordSetupLinkResult {
    userId: number;
    userName: string;
    mailSent: boolean;
    setupUrl?: string;
}
