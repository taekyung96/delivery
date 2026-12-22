package com.delivery.order.event;

/**
 * 주문 알림 이름. 바뀐 상태를 나타낸다 (ADR 0022).
 */
public enum OrderEventType {
    ORDER_PAID,
    ORDER_ACCEPTED,
    ORDER_COMPLETED,
    ORDER_CANCELED
}
