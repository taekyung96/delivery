package com.delivery.global.response;

import com.delivery.global.exception.ErrorCode;

/**
 * 모든 API 응답을 감싸는 공통 응답 형태.
 *
 * @param success 처리 성공 여부
 * @param data    성공 시 응답 데이터
 * @param error   실패 시 에러 정보
 */
public record ApiResponse<T>(boolean success, T data, ApiError error) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode) {
        return new ApiResponse<>(false, null, new ApiError(errorCode.getCode(), errorCode.getMessage()));
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, null, new ApiError(errorCode.getCode(), message));
    }

    /**
     * 에러 코드와 메시지.
     *
     * @param code    에러 코드
     * @param message 에러 메시지
     */
    public record ApiError(String code, String message) {
    }
}
