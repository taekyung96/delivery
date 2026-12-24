package com.delivery.order;

import com.delivery.order.entity.OrderEntity;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영자 주문 API와 사장님 지난 주문 API를 실제 DB로 확인한다.
 */
@Tag(TestTags.INTEGRATION)
class OrderQueryIntegrationTest extends AdminQueryIntegrationSupport {

    private OrderEntity paidOrder(Long ownerId, Long storeId, long price, boolean testOrder, OffsetDateTime paidAt) {
        Long menuId = jdbcTemplate.queryForObject("""
                INSERT INTO tb_menu (store_id, menu_name, menu_price) VALUES (?, '치킨', ?) RETURNING menu_id
                """, Long.class, storeId, price);
        OrderEntity order = OrderEntity.createTest("IT-" + UUID.randomUUID().toString().substring(0, 20), ownerId,
                storeId, menuId, "치킨", price, List.of(), 3000, paidAt);
        ReflectionTestUtils.setField(order, "testOrder", testOrder);
        ReflectionTestUtils.setField(order, "receiverPhone", "010-1234-5678");
        ReflectionTestUtils.setField(order, "deliveryAddress", "서울 강남구 테헤란로 123");
        ReflectionTestUtils.setField(order, "deliveryAddressDetail", "101동 202호");
        entityManager.persist(order);
        return order;
    }

    private OrderEntity completed(OrderEntity order) {
        order.accept(30, order.getPaidAt());
        order.complete(order.getPaidAt());
        return order;
    }

    @Test
    void adminDetail_masksContactEvenWhileInProgress() throws Exception {
        Long ownerId = createOwner(marker);
        Long storeId = createStore(ownerId, marker, "CHICKEN");
        OrderEntity order = paidOrder(ownerId, storeId, 20000, false, OffsetDateTime.now());

        String body = fetch(adminCookie(), "/api/admin/orders/{id}", order.getOrderId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.phone").value("010-****-5678"))
                .andExpect(jsonPath("$.data.address").value("서울 강남구 테헤란로 ****"))
                .andExpect(jsonPath("$.data.storeName").value(marker))
                .andExpect(jsonPath("$.data.progress[0].type").value("RECEIVED"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("123", "101동", "1234");

        fetch(adminCookie(), "/api/admin/orders/{id}", -1)
                .andExpect(jsonPath("$.error.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void adminDetail_showsPaymentOnlyWhenItExists() throws Exception {
        Long ownerId = createOwner(marker);
        Long storeId = createStore(ownerId, marker, "CHICKEN");
        OrderEntity order = paidOrder(ownerId, storeId, 20000, false, OffsetDateTime.now());

        fetch(adminCookie(), "/api/admin/orders/{id}", order.getOrderId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatusLabel").isEmpty())
                .andExpect(jsonPath("$.data.refundedAt").isEmpty());

        jdbcTemplate.update("""
                INSERT INTO tb_payment (order_id, payment_key, payment_amount, payment_status, payment_method, canceled_at)
                VALUES (?, ?, 23000, 'CANCELED', '계좌이체', now())
                """, order.getOrderId(), marker);

        fetch(adminCookie(), "/api/admin/orders/{id}", order.getOrderId())
                .andExpect(jsonPath("$.data.paymentStatusLabel").value("결제 취소"))
                .andExpect(jsonPath("$.data.paymentMethod").value("계좌이체"))
                .andExpect(jsonPath("$.data.refundedAt").isNotEmpty());
    }

    @Test
    void adminList_filtersByStatusPeriodAndKeyword() throws Exception {
        Long ownerId = createOwner(marker);
        Long storeId = createStore(ownerId, marker, "CHICKEN");
        OrderEntity paid = paidOrder(ownerId, storeId, 20000, true, OffsetDateTime.now());
        OrderEntity rejected = paidOrder(ownerId, storeId, 20000, false, OffsetDateTime.now());
        rejected.reject("SOLD_OUT", OffsetDateTime.now());
        OrderEntity old = completed(paidOrder(ownerId, storeId, 20000, false, OffsetDateTime.now()));
        entityManager.flush();
        jdbcTemplate.update("UPDATE tb_order SET created_at = now() - interval '2 days' WHERE order_id = ?",
                old.getOrderId());

        fetch(adminCookie(), "/api/admin/orders?q={q}&from={today}&to={today}&status=CLOSED", marker, today, today)
                .andExpect(jsonPath("$.data.counts.all").value(2))
                .andExpect(jsonPath("$.data.counts.paid").value(1))
                .andExpect(jsonPath("$.data.counts.completed").value(0))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.items[0].statusLabel").value("거절됨"))
                .andExpect(jsonPath("$.data.items[0].itemSummary").value("치킨"));
        fetch(adminCookie(), "/api/admin/orders?q={q}", paid.getOrderNo())
                .andExpect(jsonPath("$.data.items[0].testOrder").value(true))
                .andExpect(jsonPath("$.data.items[0].storeName").value(marker));
        fetch(adminCookie(), "/api/admin/orders?q={q}", marker)
                .andExpect(jsonPath("$.data.counts.all").value(3));
        fetch(cookie(ownerId, UserRole.OWNER), "/api/admin/orders")
                .andExpect(status().isForbidden());
    }

    @Test
    void history_onlyMyFinishedOrdersAndSalesWithoutTestOrRejected() throws Exception {
        Long ownerId = createOwner(marker);
        Long storeId = createStore(ownerId, marker, "CHICKEN");
        completed(paidOrder(ownerId, storeId, 20000, false, OffsetDateTime.now()));
        completed(paidOrder(ownerId, storeId, 50000, true, OffsetDateTime.now()));
        paidOrder(ownerId, storeId, 70000, false, OffsetDateTime.now()).reject("SOLD_OUT", OffsetDateTime.now());
        paidOrder(ownerId, storeId, 90000, false, OffsetDateTime.now());
        completed(paidOrder(ownerId, storeId, 11000, false, OffsetDateTime.now().minusDays(40)));
        Long otherId = createOwner(marker);
        completed(paidOrder(otherId, createStore(otherId, marker + "b", "CHICKEN"), 99000, false,
                OffsetDateTime.now()));

        fetch(cookie(ownerId, UserRole.OWNER), "/api/owner/orders/history?from={from}&to={to}&status=CLOSED",
                today.minusDays(6), today)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.counts.all").value(3))
                .andExpect(jsonPath("$.data.counts.completed").value(2))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.sales.count").value(1))
                .andExpect(jsonPath("$.data.sales.amount").value(23000));
        fetch(cookie(ownerId, UserRole.OWNER), "/api/owner/orders/history")
                .andExpect(jsonPath("$.data.counts.all").value(4))
                .andExpect(jsonPath("$.data.sales.amount").value(37000));
        // 종료일 다음 날부터의 주문은 넣지 않는다
        fetch(cookie(ownerId, UserRole.OWNER), "/api/owner/orders/history?from={from}&to={to}",
                today.minusDays(60), today.minusDays(7))
                .andExpect(jsonPath("$.data.counts.all").value(1))
                .andExpect(jsonPath("$.data.sales.amount").value(14000));
        fetch(cookie(ownerId, UserRole.OWNER), "/api/owner/orders/history?from={from}", today)
                .andExpect(status().isBadRequest());
        // 가게가 없는 사장님은 빈 목록
        fetch(cookie(createOwner(marker), UserRole.OWNER), "/api/owner/orders/history")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(0));
    }
}
