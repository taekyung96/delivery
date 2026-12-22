package com.delivery.mail.service.impl;

import com.delivery.mail.service.MailCampaignDispatcher;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import javax.sql.DataSource;

/** 캠페인 발송 예약 작업. 서버가 여러 대여도 한 곳에서만 실행한다 (ADR 0007). */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "10m")
@ConditionalOnProperty(name = "app.mail.campaign.scheduler-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
class MailCampaignScheduler {

    private final MailCampaignDispatcher dispatcher;

    @Bean
    LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .withTableName("tb_shedlock")
                .usingDbTime()
                .build());
    }

    @Scheduled(fixedDelay = 10_000, initialDelay = 10_000)
    @SchedulerLock(name = "mailCampaignDispatch", lockAtMostFor = "10m")
    public void run() {
        dispatcher.dispatch();
    }
}
