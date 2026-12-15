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
}
