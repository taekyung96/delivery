package com.delivery.order.vo;

import com.delivery.order.entity.OrderEntity;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderProgressResponseVoTest {

    private static final OffsetDateTime PAID_AT = OffsetDateTime.parse("2026-12-22T16:48:00+09:00");

    private static OrderEntity paidOrder() {
        return OrderEntity.createTest("T-1", 1L, 1L, 1L, "치킨", 1000, List.of(), 0, PAID_AT);
    }

    @Test
    void listOf_completedOrderInTimeOrder() {
        OrderEntity order = paidOrder();
        order.accept(30, PAID_AT.plusMinutes(1));
        order.complete(PAID_AT.plusMinutes(31));

        assertThat(OrderProgressResponseVo.listOf(order, null))
                .extracting(OrderProgressResponseVo::title, OrderProgressResponseVo::detail)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("주문 접수", null),
                        org.assertj.core.groups.Tuple.tuple("주문 수락", "조리 30분"),
                        org.assertj.core.groups.Tuple.tuple("조리 완료", null));
    }

    @Test
    void listOf_rejectedOrderShowsWhoAndWhy() {
        OrderEntity order = paidOrder();
        order.reject("SOLD_OUT", PAID_AT.plusMinutes(3));

        assertThat(OrderProgressResponseVo.listOf(order, "재료 소진"))
                .extracting(OrderProgressResponseVo::title, OrderProgressResponseVo::detail)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("주문 접수", null),
                        org.assertj.core.groups.Tuple.tuple("가게가 거절", "재료 소진"));
    }
}
