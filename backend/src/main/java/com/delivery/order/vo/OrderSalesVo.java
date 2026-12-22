package com.delivery.order.vo;

/** 기간 안의 조리 완료 건수와 금액. 테스트 주문은 뺀다. */
public record OrderSalesVo(long count, long amount) {
}
