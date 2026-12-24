package com.delivery.global.util;

import com.delivery.global.config.ClockConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 목록의 기간 조건. since 이상 until 미만이고, 전체 기간이면 둘 다 null이다.
 */
public record DatePeriod(OffsetDateTime since, OffsetDateTime until) {

    public static final DatePeriod ALL = new DatePeriod(null, null);

    /** 윤년의 1년 */
    private static final int MAX_DAYS = 366;

    /**
     * 한국 날짜 from부터 to까지(양 끝 포함)의 기간. 둘 다 null이면 전체 기간이다.
     * 하나만 있거나, 순서가 바뀌었거나, 1년을 넘으면 INVALID_INPUT.
     */
    public static DatePeriod of(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return ALL;
        }
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "기간은 1년까지 고를 수 있어요");
        }
        return new DatePeriod(startOfDay(from), startOfDay(to.plusDays(1)));
    }

    private static OffsetDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay(ClockConfig.SERVICE_ZONE).toOffsetDateTime();
    }
}
