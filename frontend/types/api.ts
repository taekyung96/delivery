/**
 * 백엔드 공통 응답 형태. backend의 ApiResponse와 짝을 이룬다.
 */
export interface ApiResponse<T> {
    success: boolean;
    data: T | null;
    error: ApiErrorBody | null;
}

/**
 * 실패 응답의 에러 정보.
 */
export interface ApiErrorBody {
    code: string;
    message: string;
    /** 실패 횟수(failureCount)·잠금 해제 시각(lockedUntil)처럼 코드별로 달라지는 부가 정보. 비어 있으면 생략된다. */
    details?: Record<string, unknown>;
}
