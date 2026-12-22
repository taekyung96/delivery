package com.delivery.order.entity;

/**
 * 취소 주체. CUSTOMER는 손님 취소, OWNER는 가게 거절, SYSTEM은 결제 대기 만료 등이다.
 */
public enum CanceledBy {
    CUSTOMER,
    OWNER,
    SYSTEM
}
