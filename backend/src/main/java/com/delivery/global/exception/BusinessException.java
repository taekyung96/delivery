package com.delivery.global.exception;

import lombok.Getter;

import java.util.Map;

/**
 * 비즈니스 규칙 위반 시 던지는 예외. ErrorCode와(선택) 응답에 함께 실을 부가 정보를 담는다.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> details;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage(), Map.of());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, Map.of());
    }

    /** 실패 횟수·잠금 해제 시각처럼 응답에 함께 실어야 하는 부가 정보가 있을 때 쓴다. */
    public BusinessException(ErrorCode errorCode, Map<String, Object> details) {
        this(errorCode, errorCode.getMessage(), details);
    }

    private BusinessException(ErrorCode errorCode, String message, Map<String, Object> details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details;
    }
}
