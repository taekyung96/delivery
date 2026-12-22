package com.delivery.sales.service.impl;

import com.delivery.sales.vo.SalesSettlementResponseVo.Week;
import com.delivery.sales.vo.SettlementStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementCalculatorTest {

    private final SettlementCalculator calculator = new SettlementCalculator(
            new SettlementProperties(new BigDecimal("5"), new BigDecimal("3")));

    private static LocalDate date(String value) {
        return LocalDate.parse(value);
    }

    @Test
    void weekStartsOnMonday_andEndsOnSunday() {
        assertThat(SettlementCalculator.weekStart(date("2026-12-21"))).isEqualTo(date("2026-12-21"));
        assertThat(SettlementCalculator.weekStart(date("2026-12-27"))).isEqualTo(date("2026-12-21"));
        assertThat(SettlementCalculator.weekStart(date("2026-12-28"))).isEqualTo(date("2026-12-28"));
    }

    @Test
    void nextSettlement_isLastWeekUntilPayDay_thenThisWeek() {
        assertThat(SettlementCalculator.nextWeekStart(date("2026-12-21"))).isEqualTo(date("2026-12-14"));
        assertThat(SettlementCalculator.nextWeekStart(date("2026-12-22"))).isEqualTo(date("2026-12-14"));
        assertThat(SettlementCalculator.nextWeekStart(date("2026-12-23"))).isEqualTo(date("2026-12-21"));
        assertThat(SettlementCalculator.nextWeekStart(date("2026-12-27"))).isEqualTo(date("2026-12-21"));
    }

    @Test
    void status_changesOnMondayAndPayDay() {
        LocalDate week = date("2026-12-14");
        assertThat(SettlementCalculator.status(week, date("2026-12-20"))).isEqualTo(SettlementStatus.CALCULATING);
        assertThat(SettlementCalculator.status(week, date("2026-12-21"))).isEqualTo(SettlementStatus.SCHEDULED);
        assertThat(SettlementCalculator.status(week, date("2026-12-22"))).isEqualTo(SettlementStatus.SCHEDULED);
        assertThat(SettlementCalculator.status(week, date("2026-12-23"))).isEqualTo(SettlementStatus.SETTLED);
    }

    @Test
    void weekAcrossNewYear_paysNextWednesday() {
        LocalDate start = SettlementCalculator.weekStart(date("2027-01-02"));
        Week week = calculator.week(start, 1, 10_000, date("2027-01-02"));
        assertThat(week.from()).isEqualTo(date("2026-12-28"));
        assertThat(week.to()).isEqualTo(date("2027-01-03"));
        assertThat(week.payDate()).isEqualTo(date("2027-01-06"));
    }

    @Test
    void fees_areRoundedEachInWon() {
        Week week = calculator.week(date("2026-12-14"), 99, 2_327_500, date("2026-12-22"));
        assertThat(week.brokerageFee()).isEqualTo(116_375);
        assertThat(week.paymentFee()).isEqualTo(69_825);
        assertThat(week.settlementAmount()).isEqualTo(2_141_300);

        // 0.5원은 올리고, 두 수수료를 따로 반올림한다 (10원: 0.5→1, 0.3→0)
        Week small = calculator.week(date("2026-12-14"), 1, 10, date("2026-12-22"));
        assertThat(small.brokerageFee()).isEqualTo(1);
        assertThat(small.paymentFee()).isZero();
        assertThat(small.settlementAmount()).isEqualTo(9);
    }

    @Test
    void zeroSales_isZero() {
        Week week = calculator.week(date("2026-12-14"), 0, 0, date("2026-12-22"));
        assertThat(week.feeAmount()).isZero();
        assertThat(week.settlementAmount()).isZero();
    }

    @Test
    void changeRate_averageAndLevel() {
        assertThat(SalesMath.changeRate(77L, 100L)).isEqualTo(-23);
        assertThat(SalesMath.changeRate(105L, 100L)).isEqualTo(5);
        assertThat(SalesMath.changeRate(2L, 3L)).isEqualTo(-33);
        assertThat(SalesMath.changeRate(0L, 100L)).isEqualTo(-100);
        assertThat(SalesMath.changeRate(100L, 0L)).isNull();
        assertThat(SalesMath.changeRate(null, 100L)).isNull();
        assertThat(SalesMath.average(198_000, 8)).isEqualTo(24_750);
        assertThat(SalesMath.average(0, 0)).isNull();
        assertThat(SalesMath.level(0, 0)).isZero();
        assertThat(SalesMath.level(276_000, 623_000)).isEqualTo(1);
        assertThat(SalesMath.level(282_000, 623_000)).isEqualTo(2);
        assertThat(SalesMath.level(508_000, 623_000)).isEqualTo(3);
    }
}
