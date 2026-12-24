package com.delivery.payment.entity;

/**
 * 결제 상태.
 */
public enum PaymentStatus {
    CONFIRMING("결제 확인 중"),
    DONE("결제 완료"),
    FAILED("결제 실패"),
    CANCEL_PENDING("취소 처리 중"),
    CANCELED("결제 취소");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
