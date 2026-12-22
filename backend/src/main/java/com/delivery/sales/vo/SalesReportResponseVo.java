package com.delivery.sales.vo;

import java.time.LocalDate;
import java.util.List;

/**
 * 기간 매출. today는 서버 기준 서울 날짜, days는 from~to의 모든 날짜(오름차순), hours는 하루 조회일 때만 0~23시다.
 */
public record SalesReportResponseVo(LocalDate today, LocalDate from, LocalDate to, Summary summary, Summary previous, Change change,
        List<Day> days, List<Hour> hours, List<Menu> menus) {

    /** average는 주문이 0건이면 null. */
    public record Summary(long amount, long count, Long average, long rejectedCount) {
    }

    /** 앞 기간 대비 증감 %. 앞 기간 값이 없거나 0이면 null. */
    public record Change(Integer amount, Integer count, Integer average, Integer rejectedCount) {
    }

    /**
     * @param level 조회 기간의 최고 매출 대비 단계. 0(매출 없음)~3
     */
    public record Day(LocalDate date, long amount, long count, Long average, long rejectedCount,
            boolean settlementDay, int level) {
    }

    public record Hour(int hour, long amount, long count) {
    }

    /**
     * @param ratio 1위 금액 대비 % (막대 길이)
     */
    public record Menu(long menuId, String menuName, long quantity, long amount, int ratio) {
    }
}
