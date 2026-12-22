package com.delivery.sales.vo;

import java.time.LocalDate;

/**
 * 사장님 홈 요약. 증감(changeRate)은 정수 %이고 비교할 매출이 없으면 null.
 */
public record SalesHomeResponseVo(LocalDate today, Today todaySales, Month month, NextSettlement nextSettlement) {

    /** 오늘 매출. 비교 대상은 지난주 같은 요일의 지금 시각까지. */
    public record Today(long amount, long count, Long average, Integer changeRate) {
    }

    /** 이번 달 매출. 비교 대상은 지난달 1일부터 같은 날짜·시각까지. */
    public record Month(long amount, Integer changeRate) {
    }

    public record NextSettlement(long amount, LocalDate payDate) {
    }
}
