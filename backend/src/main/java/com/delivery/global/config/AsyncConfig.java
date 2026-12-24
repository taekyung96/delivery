package com.delivery.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/** 요청 스레드 밖에서 실행하는 작업 설정. */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String REFUND_EXECUTOR = "refundExecutor";

    /** 환불 요청용. 대기열이 차면 버린다 — 결제 예약 작업이 이어서 처리한다. */
    @Bean(name = REFUND_EXECUTOR, defaultCandidate = false)
    Executor refundExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(100);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardPolicy());
        executor.setThreadNamePrefix("refund-");
        return executor;
    }
}
