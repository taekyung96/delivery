package com.delivery.global.util;

import com.delivery.global.config.ClockConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Set;

/**
 * 목록의 기간 조건 유틸. 날짜는 한국 달력 기준이다.
 */
public final class PeriodUtils {

    private static final Set<Integer> ALLOWED_DAYS = Set.of(1, 7, 30, 90);

    private PeriodUtils() {
    }

    /**
     * 오늘을 포함한 days일 기간의 시작 시각. days=1이 "오늘"이다.
     *
     * @return days가 null이면 전체 기간이라 null. 1·7·30·90이 아니면 INVALID_INPUT
     */
    public static OffsetDateTime since(Integer days, Clock clock) {
        if (days == null) {
            return null;
        }
        if (!ALLOWED_DAYS.contains(days)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "기간 값이 올바르지 않아요");
        }
        return LocalDate.ofInstant(clock.instant(), ClockConfig.SERVICE_ZONE)
                .minusDays(days - 1L)
                .atStartOfDay(ClockConfig.SERVICE_ZONE)
                .toOffsetDateTime();
    }
}
