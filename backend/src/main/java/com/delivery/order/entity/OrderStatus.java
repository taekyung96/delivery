package com.delivery.order.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 주문 상태와 화면 라벨 (ADR 0023).
 */
@Getter
@RequiredArgsConstructor
public enum OrderStatus {

    PAYMENT_PENDING("결제 대기"),
    PAID("새 주문"),
    COOKING("조리 중"),
    COMPLETED("조리 완료"),
    FAILED("결제 실패"),
    CANCELED("취소됨");

    private final String label;
}
