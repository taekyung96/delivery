package com.delivery.retention.service.impl;

import com.delivery.retention.service.RetentionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 보관 기간 정리 예약 작업. 매일 04:00에 서버 한 곳에서만 실행한다. */
@Slf4j
@Component
@RequiredArgsConstructor
class RetentionScheduler {

    private final RetentionService retentionService;

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    @SchedulerLock(name = "retentionCleanup", lockAtLeastFor = "1m")
    public void run() {
        // 하나가 실패해도 나머지는 실행한다
        runStep("탈퇴 회원 배송지", retentionService::eraseWithdrawnDeliveryInfo);
        runStep("로그인 기록", retentionService::deleteOldLoginRecords);
        runStep("지난 주문", retentionService::deleteOldOrders);
        runStep("멱등 키", retentionService::deleteOldIdempotencyKeys);
        runStep("사용하지 않는 파일", retentionService::deleteUnusedFiles);
    }

    private static void runStep(String name, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            log.error("보관 기간이 지난 기록을 지우지 못했어요: {}", name, e);
        }
    }
}
