package com.delivery.sales.service.impl;

import com.delivery.sales.vo.SalesSettlementResponseVo.Week;
import com.delivery.sales.vo.SettlementStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * 주간 정산 계산: 월~일 매출을 다음 주 수요일에 정산한다.
 */
final class SettlementCalculator {

    private final SettlementProperties properties;

    SettlementCalculator(SettlementProperties properties) {
        this.properties = properties;
    }

    static LocalDate weekStart(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    static LocalDate payDate(LocalDate weekStart) {
        return weekStart.plusDays(9);
    }

    static boolean isPayDay(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.WEDNESDAY;
    }

    /** 정산일이 아직 오지 않은 주 가운데 가장 이른 주의 월요일. */
    static LocalDate nextWeekStart(LocalDate today) {
        LocalDate lastWeek = weekStart(today).minusWeeks(1);
        return today.isBefore(payDate(lastWeek)) ? lastWeek : weekStart(today);
    }

    static SettlementStatus status(LocalDate weekStart, LocalDate today) {
        if (today.isBefore(weekStart.plusWeeks(1))) {
            return SettlementStatus.CALCULATING;
        }
        return today.isBefore(payDate(weekStart)) ? SettlementStatus.SCHEDULED : SettlementStatus.SETTLED;
    }

    /** 수수료는 주간 매출에 각각 곱해 원 단위로 반올림한다. */
    Week week(LocalDate weekStart, long orderCount, long salesAmount, LocalDate today) {
        long brokerageFee = fee(salesAmount, properties.brokerageFeePercent());
        long paymentFee = fee(salesAmount, properties.paymentFeePercent());
        long feeAmount = brokerageFee + paymentFee;
        SettlementStatus status = status(weekStart, today);
        return new Week(weekStart, weekStart.plusDays(6), orderCount, salesAmount, brokerageFee, paymentFee,
                feeAmount, salesAmount - feeAmount, payDate(weekStart), status, status.getLabel());
    }

    private static long fee(long amount, BigDecimal percent) {
        return BigDecimal.valueOf(amount).multiply(percent).movePointLeft(2)
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
