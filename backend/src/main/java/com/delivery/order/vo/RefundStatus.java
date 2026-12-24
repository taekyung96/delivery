package com.delivery.order.vo;

/** 손님에게 보이는 환불 상태. */
public enum RefundStatus {
    PENDING,
    DONE;

    /** 결제 상태(tb_payment.payment_status)를 바꾼다. 환불 대상이 아니거나 결제가 없으면 null. */
    public static RefundStatus of(String paymentStatus) {
        if ("CANCEL_PENDING".equals(paymentStatus)) {
            return PENDING;
        }
        return "CANCELED".equals(paymentStatus) ? DONE : null;
    }
}
