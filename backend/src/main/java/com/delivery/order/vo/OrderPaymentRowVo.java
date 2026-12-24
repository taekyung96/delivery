package com.delivery.order.vo;

import java.time.OffsetDateTime;

/**
 * 주문 1건의 결제 조회 결과 (OrderMapper).
 * @param refundFailureCode 환불에 실패해 다시 시도하는 중이 아니면 null
 */
public record OrderPaymentRowVo(String paymentStatus, String paymentMethod, OffsetDateTime canceledAt,
        String refundFailureCode, OffsetDateTime refundAttemptedAt, OffsetDateTime nextRefundAt) {

    /** 결제 상태 이름. */
    public String statusLabel() {
        return switch (paymentStatus) {
            case "CONFIRMING" -> "결제 확인 중";
            case "DONE" -> "결제 완료";
            case "FAILED" -> "결제 실패";
            case "CANCEL_PENDING" -> "취소 처리 중";
            case "CANCELED" -> "결제 취소";
            default -> paymentStatus;
        };
    }
}
