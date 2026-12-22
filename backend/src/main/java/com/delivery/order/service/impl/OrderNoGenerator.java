package com.delivery.order.service.impl;

import com.delivery.global.config.ClockConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 주문 번호를 만든다. 형식: 한국 날짜 {@code yyyyMMdd} - 영숫자 6자리.
 */
@Component
@RequiredArgsConstructor
class OrderNoGenerator {

    /** 헷갈리는 0·O·1·I를 뺀 문자. */
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int SUFFIX_LENGTH = 6;

    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    String generate() {
        String date = LocalDate.ofInstant(clock.instant(), ClockConfig.SERVICE_ZONE)
                .format(DateTimeFormatter.BASIC_ISO_DATE);
        StringBuilder orderNo = new StringBuilder(date).append('-');
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            orderNo.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return orderNo.toString();
    }
}
