package com.delivery.payment.service.impl;

import com.delivery.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 결제 재확인·만료 예약 작업. 서버가 여러 대여도 한 곳에서만 실행한다 (ADR 0007). */
@Component
@ConditionalOnProperty(name = "app.payment.scheduler-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
class PaymentScheduler {

    private final PaymentService paymentService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    @SchedulerLock(name = "paymentSettle", lockAtMostFor = "10m")
    public void run() {
        paymentService.settleUnfinished();
        paymentService.expireAbandonedOrders();
    }
}
