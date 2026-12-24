package com.delivery.order.vo;

import java.time.OffsetDateTime;

/** 주문 1건의 결제 조회 결과 (OrderMapper). */
public record OrderPaymentRowVo(String paymentStatus, String paymentMethod, OffsetDateTime canceledAt) {
}
