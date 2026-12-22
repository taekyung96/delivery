package com.delivery.sales.vo;

import java.time.LocalDate;

/** 서울 날짜 하루의 주문 수와 매출. 거절 건수 조회에서는 amount가 0이다. */
public record SalesDailyRowVo(LocalDate salesDate, long count, long amount) {
}
