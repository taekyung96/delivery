package com.delivery.global.response;

import com.delivery.global.exception.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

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
        return new ApiResponse<>(false, null, new ApiError(errorCode.getCode(), errorCode.getMessage(), Map.of()));
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, null, new ApiError(errorCode.getCode(), message, Map.of()));
    }

    /** 실패 횟수·잠금 해제 시각처럼 응답에 함께 실을 부가 정보가 있을 때 쓴다. */
    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message, Map<String, Object> details) {
        return new ApiResponse<>(false, null, new ApiError(errorCode.getCode(), message, details));
    }

    /**
     * 에러 코드와 메시지, (있으면) 실패 횟수·잠금 해제 시각 같은 부가 정보.
     *
     * @param code    에러 코드
     * @param message 에러 메시지
     * @param details 부가 정보 — 비어 있으면 응답 JSON에서 생략
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record ApiError(String code, String message, Map<String, Object> details) {
    }
}
