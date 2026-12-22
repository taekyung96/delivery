package com.delivery.global.util;

import com.delivery.global.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodUtilsTest {

    private static Clock at(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    /** 한국 자정(UTC 15:00)을 경계로 "오늘"이 바뀐다. */
    @Test
    void since_todayFollowsKoreanMidnight() {
        assertThat(PeriodUtils.since(1, at("2026-12-21T14:59:59Z")))
                .isEqualTo(OffsetDateTime.parse("2026-12-21T00:00:00+09:00"));
        assertThat(PeriodUtils.since(1, at("2026-12-21T15:00:00Z")))
                .isEqualTo(OffsetDateTime.parse("2026-12-22T00:00:00+09:00"));
    }

    @Test
    void since_includesTodayInDayCount() {
        assertThat(PeriodUtils.since(7, at("2026-12-22T03:00:00Z")))
                .isEqualTo(OffsetDateTime.parse("2026-12-16T00:00:00+09:00"));
    }

    @Test
    void since_nullIsAllPeriodAndOtherValuesRejected() {
        assertThat(PeriodUtils.since(null, at("2026-12-22T03:00:00Z"))).isNull();
        assertThatThrownBy(() -> PeriodUtils.since(2, at("2026-12-22T03:00:00Z")))
                .isInstanceOf(BusinessException.class);
    }
}
