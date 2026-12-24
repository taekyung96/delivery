package com.delivery.global.util;

import com.delivery.global.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatePeriodTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 15);

    /** 한국 자정부터, 종료일 다음 날 자정 전까지다. */
    @Test
    void of_includesBothEndDatesInKoreanTime() {
        DatePeriod period = DatePeriod.of(LocalDate.of(2026, 12, 1), DATE);

        assertThat(period.since()).isEqualTo(OffsetDateTime.parse("2026-12-01T00:00:00+09:00"));
        assertThat(period.until()).isEqualTo(OffsetDateTime.parse("2026-12-16T00:00:00+09:00"));
    }

    @Test
    void of_bothNullIsAllPeriod() {
        assertThat(DatePeriod.of(null, null)).isEqualTo(DatePeriod.ALL);
    }

    @Test
    void of_allowsUpTo366Days() {
        assertThat(DatePeriod.of(DATE.minusDays(365), DATE).since()).isNotNull();
        assertRejected(DATE.minusDays(366), DATE);
    }

    @Test
    void of_rejectsOneSidedOrReversedDates() {
        assertRejected(DATE, null);
        assertRejected(null, DATE);
        assertRejected(DATE, DATE.minusDays(1));
    }

    private static void assertRejected(LocalDate from, LocalDate to) {
        assertThatThrownBy(() -> DatePeriod.of(from, to)).isInstanceOf(BusinessException.class);
    }
}
