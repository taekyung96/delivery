package com.delivery.mail.service.impl;

import com.delivery.mail.service.MailCampaignDispatcher;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 캠페인 발송 예약 작업. 서버가 여러 대여도 한 곳에서만 실행한다 (ADR 0007). */
@Component
@ConditionalOnProperty(name = "app.mail.campaign.scheduler-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
class MailCampaignScheduler {

    private final MailCampaignDispatcher dispatcher;

    @Scheduled(fixedDelay = 10_000, initialDelay = 10_000)
    @SchedulerLock(name = "mailCampaignDispatch", lockAtMostFor = "10m")
    public void run() {
        dispatcher.dispatch();
    }
}
