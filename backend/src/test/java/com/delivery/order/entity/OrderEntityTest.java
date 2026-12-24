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

    private static OrderEntity pendingOrder() {
        OrderEntity order = OrderEntity.createPending("20261223-ABCDEF", 1L, 2L, 3000, "010-1234-5678", "주소", null,
                null);
        order.addItem(3L, "후라이드", 15000,
                List.of(new OrderItemOptionEntity.SelectedOption("추가", "치킨무", 500)), 2);
        return order;
    }

    @Test
    void createPending_computesAmountsFromItems() {
        OrderEntity order = pendingOrder();

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PAYMENT_PENDING);
        assertThat(order.getMenuAmount()).isEqualTo(31000);
        assertThat(order.getTotalAmount()).isEqualTo(34000);
        assertThat(order.isVisibleToOwner()).isFalse();
    }

    @Test
    void pay_andFailPayment_onlyFromPending() {
        OrderEntity paid = pendingOrder();
        paid.pay(NOW);
        assertThat(paid.getOrderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(paid.getPaidAt()).isEqualTo(NOW);

        OrderEntity failed = pendingOrder();
        failed.failPayment();
        assertThat(failed.getOrderStatus()).isEqualTo(OrderStatus.FAILED);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "PAYMENT_PENDING", mode = EnumSource.Mode.EXCLUDE)
    void paymentTransitions_blockedAfterPending(OrderStatus status) {
        assertBlocked(() -> orderIn(status).pay(NOW));
        assertBlocked(orderIn(status)::failPayment);
        assertBlocked(() -> orderIn(status).addItem(1L, "메뉴", 1000, List.of(), 1));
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
    void cancelByCustomer_fromPaid_cancelsByCustomer() {
        OrderEntity order = paidOrder();

        order.cancelByCustomer("ETC", "잘못 눌렀어요", NOW);

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELED);
        assertThat(order.getCanceledBy()).isEqualTo(CanceledBy.CUSTOMER);
        assertThat(order.getCancelReasonMemo()).isEqualTo("잘못 눌렀어요");
        assertThat(order.getCanceledAt()).isEqualTo(NOW);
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
        assertBlocked(() -> order.cancelByCustomer("CHANGE_MIND", null, NOW));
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
