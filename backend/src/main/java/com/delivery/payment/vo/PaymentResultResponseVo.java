package com.delivery.payment.vo;

import com.delivery.payment.entity.PaymentStatus;

/**
 * 결제 결과. 화면은 status로 성공·실패·확인 중을 나눈다.
 *
 * @param paymentMethod  승인된 결제의 수단. 그 밖에는 null
 * @param failureMessage 실패했을 때 손님에게 보일 이유. 그 밖에는 null
 */
public record PaymentResultResponseVo(PaymentStatus status, String orderNo, String storeName, String itemSummary,
        long totalAmount, String paymentMethod, String failureMessage) {
}
