package com.delivery.order.vo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderMenuSummaryTest {

    @Test
    void of_formatsByLineCountAndQuantity() {
        assertThat(OrderMenuSummary.of("양념치킨", 1, 1)).isEqualTo("양념치킨");
        assertThat(OrderMenuSummary.of("양념치킨", 2, 1)).isEqualTo("양념치킨 2개");
        assertThat(OrderMenuSummary.of("후라이드치킨", 3, 2)).isEqualTo("후라이드치킨 외 1개");
        assertThat(OrderMenuSummary.of(null, 0, 0)).isEqualTo("—");
    }
}
