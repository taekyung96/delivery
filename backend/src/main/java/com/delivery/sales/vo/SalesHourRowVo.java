package com.delivery.sales.vo;

/** 서울 시각 한 시간(0~23)의 주문 수와 매출. */
public record SalesHourRowVo(int hour, long count, long amount) {
}
