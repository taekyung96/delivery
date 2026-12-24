package com.delivery.order.entity;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 주문 상태 전이 — 허용 3개와 나머지 전부 차단.
 */
class OrderEntityTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-22T01:00:00Z");

    private static OrderEntity paidOrder() {
        return OrderEntity.createTest("20261222-ABCDEF", 1L, 2L, 3L, "후라이드", 15000, List.of(), 3000, NOW);
    }

    private static OrderEntity orderIn(OrderStatus status) {
        OrderEntity order = paidOrder();
        ReflectionTestUtils.setField(order, "orderStatus", status);
        return order;
    }

    private static void assertBlocked(Runnable transition) {
        assertThatThrownBy(transition::run)
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ORDER_ALREADY_CHANGED));
    }

    @Test
    void createTest_isPaidAndAmountsComputed() {
        OrderEntity order = paidOrder();

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getMenuAmount()).isEqualTo(15000);
        assertThat(order.getTotalAmount()).isEqualTo(18000);
        assertThat(order.getPaidAt()).isEqualTo(NOW);
        assertThat(order.isTestOrder()).isTrue();
    }

    @Test
    void accept_fromPaid_startsCooking() {
        OrderEntity order = paidOrder();

        order.accept(20, NOW);

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.COOKING);
        assertThat(order.getExpectedCookMinutes()).isEqualTo(20);
        assertThat(order.getAcceptedAt()).isEqualTo(NOW);
        assertThat(order.getStatusLabel()).isEqualTo("조리 중");
    }

    @Test
    void reject_fromPaid_cancelsByOwner() {
        OrderEntity order = paidOrder();

        order.reject("TOO_BUSY", NOW);

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELED);
        assertThat(order.getCanceledBy()).isEqualTo(CanceledBy.OWNER);
        assertThat(order.getCancelReasonCode()).isEqualTo("TOO_BUSY");
        assertThat(order.getFinishedAt()).isEqualTo(NOW);
        assertThat(order.getStatusLabel()).isEqualTo("거절됨");
    }

    @Test
    void complete_fromCooking_completes() {
        OrderEntity order = orderIn(OrderStatus.COOKING);

        order.complete(NOW);

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getFinishedAt()).isEqualTo(NOW);
        assertThat(order.getStatusLabel()).isEqualTo("조리 완료");
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "PAID", mode = EnumSource.Mode.EXCLUDE)
    void acceptAndReject_notPaid_blocked(OrderStatus status) {
        OrderEntity order = orderIn(status);

        assertBlocked(() -> order.accept(30, NOW));
        assertBlocked(() -> order.reject("TOO_BUSY", NOW));
        assertThat(order.getOrderStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "COOKING", mode = EnumSource.Mode.EXCLUDE)
    void complete_notCooking_blocked(OrderStatus status) {
        OrderEntity order = orderIn(status);

        assertBlocked(() -> order.complete(NOW));
        assertThat(order.getOrderStatus()).isEqualTo(status);
    }
}
