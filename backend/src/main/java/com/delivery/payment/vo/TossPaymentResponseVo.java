package com.delivery.payment.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

/**
 * 토스 결제 응답 중 쓰는 값. 카드 번호 같은 나머지 값은 읽지 않는다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentResponseVo(String orderId, String status, long totalAmount, String method,
        OffsetDateTime approvedAt) {
}
