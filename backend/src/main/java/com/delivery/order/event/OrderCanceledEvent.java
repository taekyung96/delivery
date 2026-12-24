package com.delivery.order.event;

/** 주문이 취소·거절됐다. 주문 상태를 바꾼 트랜잭션 안에서 발행한다. */
public record OrderCanceledEvent(Long orderId) {
}
