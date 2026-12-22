package com.delivery.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * 현재 시각을 주입받아 쓰게 하는 Clock 빈. 테스트에서 시각을 고정할 수 있다.
 */
@Configuration
public class ClockConfig {

    /** 날짜 계산·표시에 쓰는 서비스 시간대. */
    public static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
