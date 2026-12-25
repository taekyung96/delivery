package com.delivery.order.service.impl;

import com.delivery.global.config.ClockConfig;
import com.delivery.global.util.ExcelUtils;
import com.delivery.order.vo.OrderListItemResponseVo;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 주문 목록 엑셀. 연락처·주소·요청 사항은 넣지 않는다. */
final class OrderListWorkbook {

    private static final DateTimeFormatter ORDERED_AT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ClockConfig.SERVICE_ZONE);

    private OrderListWorkbook() {
    }

    /** 사장님 지난 주문. */
    static byte[] history(List<OrderListItemResponseVo> orders) {
        return ExcelUtils.write("지난 주문", List.of("접수", "주문번호", "메뉴", "금액", "상태", "구분"),
                orders.stream()
                        .map(order -> List.of(orderedAt(order.orderedAt()), order.orderNo(), order.itemSummary(),
                                order.totalAmount(), order.statusLabel(), kind(order)))
                        .toList());
    }

    /** 운영자 주문 조회. */
    static byte[] admin(List<OrderListItemResponseVo> orders) {
        return ExcelUtils.write("주문 조회", List.of("주문번호", "가게", "메뉴", "금액", "상태", "구분", "접수"),
                orders.stream()
                        .map(order -> List.of(order.orderNo(), order.storeName(), order.itemSummary(),
                                order.totalAmount(), order.statusLabel(), kind(order), orderedAt(order.orderedAt())))
                        .toList());
    }

    /**
     * 다운로드 기록에 남길 조회 조건. 검색어는 있었는지만 적는다.
     *
     * @param from 전체 기간이면 null
     */
    static String condition(LocalDate from, LocalDate to, String statusLabel, boolean searched) {
        return (from == null ? "전체 기간" : "기간 " + from + " ~ " + to) + " · 상태 " + statusLabel
                + (searched ? " · 검색어 있음" : "");
    }

    private static String kind(OrderListItemResponseVo order) {
        return order.testOrder() ? "테스트" : "";
    }

    private static String orderedAt(OffsetDateTime orderedAt) {
        return ORDERED_AT.format(orderedAt);
    }
}
