package com.delivery.payment.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스 에러 응답.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossErrorResponseVo(String code) {
}
