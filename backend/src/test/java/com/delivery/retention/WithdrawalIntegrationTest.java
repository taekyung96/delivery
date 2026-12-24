package com.delivery.retention;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.repository.OrderRepository;
import com.delivery.retention.service.RetentionService;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.delivery.support.ConcurrentRequests.async;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 손님 탈퇴와 보관 기간이 지난 기록 정리를 실제 DB와 보안 설정으로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class WithdrawalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private StoreService storeService;
    @Autowired
    private MenuService menuService;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private RetentionService retentionService;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private final String socialId = "withdraw-" + UUID.randomUUID();
    private Long ownerId;
    private Long customerId;
    private Long storeId;
    private Long menuId;
    private Cookie customer;

    @BeforeEach
    void setUp() {
        ownerId = userService.createOwnerWithPassword("withdraw-" + UUID.randomUUID() + "@test.com", "OwnerPass1!",
                "사장님").userId();
        storeId = storeService.saveMyStore(ownerId, new StoreSaveRequestVo("탈퇴 가게", Set.of("CHICKEN"), 10000L, 3000L))
                .storeId();
        menuId = menuService.createMenu(ownerId, new MenuSaveRequestVo("후라이드", null, 15000L, null, null)).menuId();
        customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, socialId, "배고픈고양이");
        customer = new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(customerId, UserRole.CUSTOMER, false));
    }

    @AfterEach
    void cleanUp() {
        String orders = "(SELECT order_id FROM tb_order WHERE store_id = ?)";
        for (String table : List.of("tb_review", "tb_payment", "tb_order_item")) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE order_id IN " + orders, storeId);
        }
        for (String table : List.of("tb_order", "tb_menu", "tb_store_category", "tb_store")) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE store_id = ?", storeId);
        }
        List.of(ownerId, customerId).forEach(userId -> {
            jdbcTemplate.update("DELETE FROM tb_owner_download_log WHERE owner_user_id = ?", userId);
            for (String table : List.of("tb_user_address", "tb_idempotency_key", "tb_social_account",
                    "tb_refresh_token", "tb_password_setup_token", "tb_user_login_history",
                    "tb_user_password_history", "tb_user")) {
                jdbcTemplate.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
            }
        });
    }

    @Test
    void withdraw_erasesPersonalInfo_andKeepsOrder() throws Exception {
        long orderId = order("COMPLETED", "DONE");
        addAddress().andExpect(status().isOk());
        addRefreshToken("now() + interval '1 day'");

        withdraw().andExpect(status().isOk())
                .andExpect(cookie().maxAge("ACCESS_TOKEN", 0))
                .andExpect(cookie().maxAge("REFRESH_TOKEN", 0));

        assertThat(jdbcTemplate.queryForMap("SELECT user_name, user_status, withdrawn_at IS NOT NULL AS withdrawn "
                + "FROM tb_user WHERE user_id = ?", customerId))
                .containsEntry("user_name", "탈퇴한 회원")
                .containsEntry("user_status", "WITHDRAWN")
                .containsEntry("withdrawn", true);
        assertThat(count("tb_social_account")).isZero();
        assertThat(count("tb_user_address")).isZero();
        assertThat(count("tb_refresh_token WHERE revoked_yn = 'N' AND")).isZero();
        assertThat(deliveryInfo(orderId)).allSatisfy((column, value) -> assertThat(value).as(column).isNull());
        assertThat(jdbcTemplate.queryForObject("SELECT total_amount FROM tb_order WHERE order_id = ?", Long.class,
                orderId)).isEqualTo(18000L);
        // 이미 받은 Access 토큰도 바로 막힌다
        mockMvc.perform(get("/api/my").cookie(customer)).andExpect(status().isUnauthorized());
        // 사장님은 지워진 주문도 본다
        mockMvc.perform(get("/api/owner/orders/{id}", orderId)
                        .cookie(new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(ownerId, UserRole.OWNER, false))))
                .andExpect(status().isOk());
    }

    @Test
    void withdrawnCustomer_becomesNewCustomerOnNextLogin() throws Exception {
        withdraw().andExpect(status().isOk());

        assertThat(userService.findUserIdBySocial(SocialProvider.KAKAO, socialId)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"PAID,DONE", "COOKING,DONE", "PAYMENT_PENDING,CONFIRMING",
            "CANCELED,CANCEL_PENDING", "FAILED,CANCEL_PENDING"})
    void withdraw_isBlockedWhileOrderOrRefundIsUnfinished(String orderStatus, String paymentStatus) throws Exception {
        long orderId = order(orderStatus, paymentStatus);

        withdraw().andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("WITHDRAW_BLOCKED"));

        assertThat(count("tb_social_account")).isEqualTo(1);
        assertThat(deliveryInfo(orderId).get("delivery_address_enc")).isNotNull();
        mockMvc.perform(get("/api/orders?unfinished=true").cookie(customer))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].storeName").value("탈퇴 가게"));
    }

    @Test
    void unfinishedOrders_leavesOutFinishedOnes() throws Exception {
        order("COMPLETED", "DONE");
        order("CANCELED", "CANCELED");

        mockMvc.perform(get("/api/orders?unfinished=true").cookie(customer))
                .andExpect(jsonPath("$.data").isEmpty());
        mockMvc.perform(get("/api/orders").cookie(customer)).andExpect(jsonPath("$.data.length()").value(2));
    }

    /** 결제하지 않은 주문은 탈퇴를 막지 않고, 나중에 결제되지도 않는다. */
    @Test
    void withdraw_failsOrderThatWasNeverPaid() throws Exception {
        long orderId = order("PAYMENT_PENDING", null);

        withdraw().andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject("SELECT order_status FROM tb_order WHERE order_id = ?", String.class,
                orderId)).isEqualTo("FAILED");
    }

    @Test
    void withdraw_onlyForCustomers() throws Exception {
        mockMvc.perform(delete("/api/my").with(csrf())).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/my").with(csrf())
                        .cookie(new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(ownerId, UserRole.OWNER, false))))
                .andExpect(status().isForbidden());
    }

    @Test
    void storeReview_showsWithdrawnCustomerUnmasked() throws Exception {
        long orderId = order("COMPLETED", "DONE");
        review(orderId);
        withdraw().andExpect(status().isOk());

        mockMvc.perform(get("/api/stores/{id}/reviews", storeId))
                .andExpect(jsonPath("$.data.items[0].userName").value("탈퇴한 회원"))
                .andExpect(jsonPath("$.data.items[0].content").value(containsString("바삭")));
    }

    /** 탈퇴가 끝나기를 기다린 배송지 저장은 거절된다. */
    @Test
    void addAddress_waitingForWithdrawal_isRejected() throws Exception {
        CompletableFuture<MvcResult> request = transactionTemplate.execute(tx -> {
            jdbcTemplate.queryForList("SELECT user_id FROM tb_user WHERE user_id = ? FOR NO KEY UPDATE", customerId);
            CompletableFuture<MvcResult> pending =
                    async(() -> addAddress().andReturn());
            awaitLockWait("tb_user");
            jdbcTemplate.update("UPDATE tb_user SET user_status = 'WITHDRAWN', withdrawn_at = now() "
                    + "WHERE user_id = ?", customerId);
            return pending;
        });

        assertThat(request.join().getResponse().getStatus()).isEqualTo(401);
        assertThat(count("tb_user_address")).isZero();
    }

    /** 탈퇴가 주문 잠금을 기다리는 사이 결제 승인이 시작되면 탈퇴를 거절한다. */
    @Test
    void withdraw_waitingForPaymentStart_isBlocked() throws Exception {
        long orderId = order("PAYMENT_PENDING", null);
        CompletableFuture<MvcResult> request = transactionTemplate.execute(tx -> {
            jdbcTemplate.queryForList("SELECT order_id FROM tb_order WHERE order_id = ? FOR NO KEY UPDATE", orderId);
            CompletableFuture<MvcResult> pending = async(() -> withdraw().andReturn());
            awaitLockWait("tb_order");
            jdbcTemplate.update("INSERT INTO tb_payment (order_id, payment_key, payment_amount, payment_status) "
                    + "VALUES (?, ?, 18000, 'CONFIRMING')", orderId, "withdraw-" + UUID.randomUUID());
            return pending;
        });

        assertThat(request.join().getResponse().getStatus()).isEqualTo(409);
        assertThat(count("tb_social_account")).isEqualTo(1);
    }

    @Test
    void retention_erasesDeliveryInfoLeftByWithdrawnCustomer() throws Exception {
        withdraw().andExpect(status().isOk());
        long orderId = order("FAILED", null);

        retentionService.eraseWithdrawnDeliveryInfo();

        assertThat(deliveryInfo(orderId).values()).containsOnlyNulls();
    }

    @Test
    void retention_deletesOldLoginHistory_andExpiredTokens() {
        for (String age : List.of("366 days", "364 days")) {
            jdbcTemplate.update("INSERT INTO tb_user_login_history (user_id, login_type, success_yn, client_ip, created_at) "
                    + "VALUES (?, 'KAKAO', 'Y', '127.0.0.1', now() - interval '" + age + "')", customerId);
            jdbcTemplate.update("INSERT INTO tb_owner_download_log (owner_user_id, download_type, download_condition, "
                    + "row_count, client_ip, created_at) VALUES (?, 'SALES', '기간', 1, '127.0.0.1', "
                    + "now() - interval '" + age + "')", ownerId);
        }
        addRefreshToken("now() - interval '1 minute'");
        addRefreshToken("now() + interval '1 day'");
        for (String expiresAt : List.of("now() - interval '1 minute'", "now() + interval '1 hour'")) {
            jdbcTemplate.update("INSERT INTO tb_password_setup_token (user_id, token_hash, expires_at) VALUES (?, ?, "
                    + expiresAt + ")", ownerId, hash());
        }

        retentionService.deleteOldLoginRecords();

        assertThat(count("tb_user_login_history")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_owner_download_log WHERE owner_user_id = ?",
                Integer.class, ownerId)).isEqualTo(1);
        assertThat(count("tb_refresh_token")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_password_setup_token WHERE user_id = ?",
                Integer.class, ownerId)).isEqualTo(1);
    }

    @Test
    void retention_deletesOrdersOver5Years_onlyOfWithdrawnCustomers() throws Exception {
        long old = order("COMPLETED", "DONE");
        long recent = order("COMPLETED", "DONE");
        review(old);
        jdbcTemplate.update("UPDATE tb_order SET created_at = now() - interval '5 years 1 day' WHERE order_id = ?", old);
        jdbcTemplate.update("UPDATE tb_order SET created_at = now() - interval '5 years' + interval '1 day' "
                + "WHERE order_id = ?", recent);

        retentionService.deleteOldOrders();
        assertThat(orderRepository.existsById(old)).isTrue();

        withdraw().andExpect(status().isOk());
        retentionService.deleteOldOrders();

        assertThat(orderRepository.existsById(old)).isFalse();
        assertThat(orderRepository.existsById(recent)).isTrue();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_payment WHERE order_id = ?", Integer.class,
                recent)).isEqualTo(1);
    }

    private ResultActions withdraw() throws Exception {
        return mockMvc.perform(delete("/api/my").cookie(customer).with(csrf()));
    }

    private ResultActions addAddress() throws Exception {
        return mockMvc.perform(post("/api/my/addresses").cookie(customer).with(csrf())
                .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"addressName":"집","address":"서울 강남구 테헤란로 123","addressDetail":"401호",
                         "receiverPhone":"010-1234-5678","defaultAddress":true}"""));
    }

    /** 원하는 상태의 주문을 만든다. paymentStatus가 null이면 결제가 없다. */
    private long order(String orderStatus, String paymentStatus) {
        OrderEntity order = OrderEntity.createPending("W" + UUID.randomUUID().toString().substring(0, 20), customerId,
                storeId, 3000L, "010-1234-5678", "서울 강남구 테헤란로 123", "401호", "공동현관 1234");
        order.addItem(menuId, "후라이드", 15000L, List.of(), 1);
        long orderId = orderRepository.save(order).getOrderId();
        jdbcTemplate.update("UPDATE tb_order SET order_status = ?, completed_at = CASE WHEN ? = 'COMPLETED' THEN now() END "
                + "WHERE order_id = ?", orderStatus, orderStatus, orderId);
        if (paymentStatus != null) {
            jdbcTemplate.update("INSERT INTO tb_payment (order_id, payment_key, payment_amount, payment_status) "
                    + "VALUES (?, ?, 18000, ?)", orderId, "withdraw-" + UUID.randomUUID(), paymentStatus);
        }
        return orderId;
    }

    private void review(long orderId) {
        jdbcTemplate.update("INSERT INTO tb_review (order_id, store_id, user_id, rating, review_content) "
                + "VALUES (?, ?, ?, 5, '겉은 바삭하고 속은 촉촉해요')", orderId, storeId, customerId);
    }

    private Map<String, Object> deliveryInfo(long orderId) {
        return jdbcTemplate.queryForMap("SELECT delivery_address_enc, delivery_address_detail_enc, receiver_phone_enc, "
                + "request_memo, cancel_reason_memo FROM tb_order WHERE order_id = ?", orderId);
    }

    private void addRefreshToken(String expiresAt) {
        jdbcTemplate.update("INSERT INTO tb_refresh_token (user_id, token_hash, expires_at, last_active_at) "
                + "VALUES (?, ?, " + expiresAt + ", now())", customerId, hash());
    }

    private static String hash() {
        return UUID.randomUUID().toString().replace("-", "").repeat(2);
    }

    private int count(String table) {
        String condition = table.contains("WHERE") ? " user_id = ?" : " WHERE user_id = ?";
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table + condition, Integer.class, customerId);
    }

    private void awaitLockWait(String table) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            jdbcTemplate.execute("SELECT pg_stat_clear_snapshot()");
            Integer waiting = jdbcTemplate.queryForObject("SELECT count(*) FROM pg_stat_activity "
                    + "WHERE datname = current_database() AND wait_event_type = 'Lock' AND query ILIKE ?",
                    Integer.class, "%" + table + " %");
            if (waiting != null && waiting > 0) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("요청이 잠금을 기다리지 않았어요: " + table);
    }
}
