package com.delivery.payment.service.impl;

import com.delivery.global.config.AsyncConfig;
import com.delivery.order.event.OrderCanceledEvent;
import com.delivery.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 주문이 취소되면 결제를 환불한다. */
@Component
@RequiredArgsConstructor
class PaymentRefundListener {

    private final PaymentRecorder recorder;
    private final PaymentService paymentService;

    /** 주문 취소와 함께 확정돼야 해서 커밋 전에 같은 트랜잭션에서 남긴다. */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void requireRefund(OrderCanceledEvent event) {
        recorder.requireRefund(event.orderId());
    }

    /** 커밋 직후의 스레드는 아직 DB 연결을 쥐고 있어 다른 스레드에서 토스를 부른다. */
    @Async(AsyncConfig.REFUND_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void refund(OrderCanceledEvent event) {
        paymentService.refund(event.orderId());
    }
}
