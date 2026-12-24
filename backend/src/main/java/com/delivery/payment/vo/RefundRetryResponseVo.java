package com.delivery.payment.vo;

/** 환불을 다시 요청한 결과. false면 아직 환불되지 않아 예약 작업이 이어서 시도한다. */
public record RefundRetryResponseVo(boolean refunded) {
}
