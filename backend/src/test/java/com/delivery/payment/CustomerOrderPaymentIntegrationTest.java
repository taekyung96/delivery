package com.delivery.payment;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.config.ClockConfig;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.payment.mapper.PaymentMapper;
import com.delivery.payment.repository.PaymentRepository;
import com.delivery.payment.service.PaymentService;
import com.delivery.payment.toss.TossClient;
import com.delivery.payment.toss.TossResult;
import com.delivery.payment.vo.TossPaymentResponseVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static com.delivery.support.ConcurrentRequests.async;
import static com.delivery.support.ConcurrentRequests.awaitBlockedOrderUpdates;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 손님 주문부터 결제 승인까지를 실제 DB와 보안 설정으로 확인한다. 토스 호출만 가짜다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class CustomerOrderPaymentIntegrationTest {

    /** 메뉴 15,000원 + 배달팁 3,000원. */
    private static final long TOTAL = 18000;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private StoreService storeService;
    @Autowired
    private MenuService menuService;
    @Autowired
    private PaymentService paymentService;
    @Autowired
    private PaymentMapper paymentMapper;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @MockitoBean
    private TossClient tossClient;
    @MockitoSpyBean
    private PaymentRepository paymentRepository;

    private Long ownerId;
    private Long customerId;
    private Long storeId;
    private Long menuId;
    private Cookie customer;
    private final String paymentKey = "test-key-" + UUID.randomUUID();

    @BeforeEach
    void setUp() {
        ownerId = userService.createOwnerWithPassword("pay-" + UUID.randomUUID() + "@test.com", "OwnerPass1!", "사장님")
                .userId();
        storeId = storeService.saveMyStore(ownerId, new StoreSaveRequestVo("결제 가게", Set.of("CHICKEN"), 10000L, 3000L))
                .storeId();
        storeService.changeOpen(ownerId, true);
        MenuItemResponseVo menu = menuService.createMenu(ownerId,
                new MenuSaveRequestVo("후라이드", null, 15000L, null, null));
        menuId = menu.menuId();
        customerId = createCustomer();
        customer = cookie(customerId, UserRole.CUSTOMER);
    }

    @AfterEach
    void cleanUp() {
        String orders = "(SELECT order_id FROM tb_order WHERE store_id = ?)";
        jdbcTemplate.update("DELETE FROM tb_payment WHERE order_id IN " + orders, storeId);
        jdbcTemplate.update("DELETE FROM tb_order_item WHERE order_id IN " + orders, storeId);
        jdbcTemplate.update("DELETE FROM tb_order WHERE store_id = ?", storeId);
        jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id = ?", storeId);
        jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id = ?", storeId);
        jdbcTemplate.update("DELETE FROM tb_store WHERE store_id = ?", storeId);
        List.of(ownerId, customerId).forEach(userId -> {
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        });
    }

    private Long createCustomer() {
        return userService.registerSocialCustomer(SocialProvider.KAKAO, "pay-" + UUID.randomUUID(), "손님");
    }

    private Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    private String cart(Long menu, int quantity) {
        return "\"storeId\":" + storeId + ",\"items\":[{\"menuId\":" + menu + ",\"menuOptionIds\":[],\"quantity\":"
                + quantity + "}]";
    }

    private ResultActions createOrder(Long menu, int quantity, long expectedTotal) throws Exception {
        return mockMvc.perform(post("/api/orders").with(csrf()).cookie(customer)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{" + cart(menu, quantity) + ",\"deliveryAddress\":\"서울 강남구 테헤란로 123\","
                        + "\"deliveryAddressDetail\":\"101호\",\"receiverPhone\":\"010-1234-5678\","
                        + "\"requestMemo\":\"\",\"expectedTotalAmount\":" + expectedTotal + "}"));
    }

    private String createOrder() throws Exception {
        String body = createOrder(menuId, 1, TOTAL).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalAmount").value(TOTAL))
                .andExpect(jsonPath("$.data.orderName").value("후라이드"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.orderNo");
    }

    private ResultActions confirm(Cookie access, String orderNo, long amount) throws Exception {
        return mockMvc.perform(post("/api/payments/confirm").with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"paymentKey\":\"" + paymentKey + "\",\"orderNo\":\"" + orderNo + "\",\"amount\":" + amount
                        + "}"));
    }

    private void tossConfirms(TossResult result) {
        when(tossClient.confirm(anyString(), anyString(), anyLong())).thenReturn(result);
    }

    private static TossResult approved(String orderNo, long amount) {
        return new TossResult.Approved(new TossPaymentResponseVo(orderNo, "DONE", amount, "카드", OffsetDateTime.now()));
    }

    private void assertStatuses(String orderNo, String orderStatus, String paymentStatus) {
        assertThat(jdbcTemplate.queryForObject("SELECT order_status FROM tb_order WHERE order_no = ?", String.class,
                orderNo)).isEqualTo(orderStatus);
        assertThat(jdbcTemplate.queryForList("SELECT p.payment_status FROM tb_payment p JOIN tb_order o "
                + "ON o.order_id = p.order_id WHERE o.order_no = ?", String.class, orderNo))
                .isEqualTo(paymentStatus == null ? List.of() : List.of(paymentStatus));
    }

    /** 결제까지 끝난 주문을 만든다. */
    private String paidOrder() throws Exception {
        String orderNo = createOrder();
        tossConfirms(approved(orderNo, TOTAL));
        confirm(customer, orderNo, TOTAL).andExpect(jsonPath("$.data.status").value("DONE"));
        return orderNo;
    }

    private long orderId(String orderNo) {
        return jdbcTemplate.queryForObject("SELECT order_id FROM tb_order WHERE order_no = ?", Long.class, orderNo);
    }

    private ResultActions cancel(Cookie access, String orderNo, String reasonCode, String memo) throws Exception {
        return mockMvc.perform(post("/api/orders/{no}/cancel", orderNo).with(csrf()).cookie(access)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reasonCode\":\"" + reasonCode + "\",\"memo\":\"" + memo + "\"}"));
    }

    private ResultActions ownerSends(String orderNo, String action, String body) throws Exception {
        return mockMvc.perform(post("/api/owner/orders/{id}/" + action, orderId(orderNo)).with(csrf())
                .cookie(cookie(ownerId, UserRole.OWNER))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions reject(String orderNo) throws Exception {
        return ownerSends(orderNo, "reject", "{\"reasonCode\":\"OUT_OF_STOCK\"}");
    }

    private void tossCancels(TossResult result) {
        when(tossClient.cancel(eq(paymentKey), anyString())).thenReturn(result);
    }

    /** 환불은 다른 스레드에서 하므로 결과가 저장될 때까지 기다린다. */
    private void awaitPaymentStatus(String orderNo, String expected) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        String sql = "SELECT payment_status FROM tb_payment WHERE order_id = ?";
        long orderId = orderId(orderNo);
        while (System.nanoTime() < deadline
                && !expected.equals(jdbcTemplate.queryForObject(sql, String.class, orderId))) {
            Thread.sleep(50);
        }
        assertThat(jdbcTemplate.queryForObject(sql, String.class, orderId)).isEqualTo(expected);
    }

    @Test
    void rejectedOrder_isRefunded() throws Exception {
        String orderNo = paidOrder();
        tossCancels(new TossResult.Canceled());

        reject(orderNo).andExpect(status().isOk());

        awaitPaymentStatus(orderNo, "CANCELED");
        assertStatuses(orderNo, "CANCELED", "CANCELED");
        verify(tossClient).cancel(paymentKey, "가게가 주문을 받지 못해 취소해요");
        mockMvc.perform(get("/api/orders/{no}", orderNo).cookie(customer))
                .andExpect(jsonPath("$.data.refundStatus").value("DONE"))
                .andExpect(jsonPath("$.data.refundedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.paymentMethod").value("카드"));
        mockMvc.perform(get("/api/orders").cookie(customer))
                .andExpect(jsonPath("$.data[0].refundStatus").value("DONE"))
                .andExpect(jsonPath("$.data[0].orderNo").value(orderNo));
    }

    @Test
    void customerCancel_refunds_andKeepsMemoOnlyForEtc() throws Exception {
        String orderNo = paidOrder();
        tossCancels(new TossResult.Canceled());

        cancel(customer, orderNo, "ETC", " 잘못 눌렀어요 ").andExpect(status().isOk());

        awaitPaymentStatus(orderNo, "CANCELED");
        assertStatuses(orderNo, "CANCELED", "CANCELED");
        verify(tossClient).cancel(paymentKey, "손님이 주문을 취소했어요");
        assertThat(jdbcTemplate.queryForMap("SELECT canceled_by, cancel_reason_code, cancel_reason_memo "
                + "FROM tb_order WHERE order_no = ?", orderNo))
                .containsEntry("canceled_by", "CUSTOMER")
                .containsEntry("cancel_reason_code", "ETC")
                .containsEntry("cancel_reason_memo", "잘못 눌렀어요");

        cancel(customer, orderNo, "ETC", "").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ORDER_ALREADY_CHANGED"));
    }

    @Test
    void customerCancel_rejectsBadInput_othersOrder_andAcceptedOrder() throws Exception {
        String orderNo = paidOrder();
        cancel(customer, orderNo, "OUT_OF_STOCK", "").andExpect(status().isBadRequest());
        cancel(customer, orderNo, "ETC", "가".repeat(101)).andExpect(status().isBadRequest());
        Long otherId = createCustomer();
        try {
            cancel(cookie(otherId, UserRole.CUSTOMER), orderNo, "CHANGE_MIND", "").andExpect(status().isNotFound());
        } finally {
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", otherId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", otherId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", otherId);
        }
        ownerSends(orderNo, "accept", "{\"cookMinutes\":20}").andExpect(status().isOk());

        cancel(customer, orderNo, "CHANGE_MIND", "").andExpect(status().isConflict());

        assertStatuses(orderNo, "COOKING", "DONE");
        verify(tossClient, never()).cancel(any(), any());
    }

    @Test
    void orderWithoutPayment_isCanceledWithoutRefund() throws Exception {
        String orderNo = createOrder();
        jdbcTemplate.update("UPDATE tb_order SET order_status = 'PAID', paid_at = now() WHERE order_no = ?", orderNo);

        cancel(customer, orderNo, "CHANGE_MIND", "버려지는 메모").andExpect(status().isOk());

        assertStatuses(orderNo, "CANCELED", null);
        mockMvc.perform(get("/api/orders/{no}", orderNo).cookie(customer))
                .andExpect(jsonPath("$.data.refundStatus").value(nullValue()))
                .andExpect(jsonPath("$.data.paymentMethod").value(nullValue()));
        assertThat(jdbcTemplate.queryForObject("SELECT cancel_reason_memo FROM tb_order WHERE order_no = ?",
                String.class, orderNo)).isNull();
        verify(tossClient, never()).cancel(any(), any());
    }

    @Test
    void refundSaveFailure_rollsBackOrderCancel() throws Exception {
        String orderNo = paidOrder();
        doThrow(new IllegalStateException("저장 실패")).when(paymentRepository).findByOrderId(orderId(orderNo));

        reject(orderNo).andExpect(status().isInternalServerError());
        cancel(customer, orderNo, "CHANGE_MIND", "").andExpect(status().isInternalServerError());

        assertStatuses(orderNo, "PAID", "DONE");
        verify(tossClient, never()).cancel(any(), any());
    }

    @Test
    void failedRefund_isRetriedByScheduler_withSameReason() throws Exception {
        String orderNo = paidOrder();
        failRefund(orderNo);
        assertStatuses(orderNo, "CANCELED", "CANCEL_PENDING");
        mockMvc.perform(get("/api/orders/{no}", orderNo).cookie(customer))
                .andExpect(jsonPath("$.data.refundStatus").value("PENDING"));

        when(tossClient.find(paymentKey)).thenReturn(approved(orderNo, TOTAL));
        tossCancels(new TossResult.Canceled());
        ageRefund(orderNo, 1, 2);
        paymentService.settleUnfinished();

        assertStatuses(orderNo, "CANCELED", "CANCELED");
        verify(tossClient, times(2)).cancel(paymentKey, "손님이 주문을 취소했어요");
    }

    /** 실패 횟수별로 아직 기다려야 하는 시간과 다시 시도하는 시간. */
    @ParameterizedTest
    @CsvSource({"1,0,1", "3,0,1", "4,9,10", "6,9,10", "7,59,60", "30,59,60"})
    void refundRetry_waitsLongerAsFailuresGrow(int failures, int waiting, int due) throws Exception {
        String orderNo = paidOrder();
        failRefund(orderNo);
        when(tossClient.find(paymentKey)).thenReturn(approved(orderNo, TOTAL));
        agePayment(orderNo, 600);

        ageRefund(orderNo, failures, waiting);
        paymentService.settleUnfinished();
        verify(tossClient, times(1)).cancel(eq(paymentKey), anyString());

        ageRefund(orderNo, failures, due);
        paymentService.settleUnfinished();
        verify(tossClient, times(2)).cancel(eq(paymentKey), anyString());
        assertThat(refundFailureCount(orderNo)).isEqualTo(failures + 1);
    }

    @Test
    void admin_findsFailedRefund_andRetriesIt() throws Exception {
        String orderNo = paidOrder();
        failRefund(orderNo);
        Long adminId = createAdmin();
        try {
            Cookie admin = cookie(adminId, UserRole.ADMIN);
            long orderId = orderId(orderNo);
            LocalDate today = LocalDate.now(ClockConfig.SERVICE_ZONE);
            // 기간을 좁혀도 환불 실패는 전체 기간에서 찾는다
            jdbcTemplate.update("UPDATE tb_order SET created_at = now() - interval '40 days' WHERE order_no = ?",
                    orderNo);
            mockMvc.perform(get("/api/admin/orders?status=REFUND_FAILED&from={today}&to={today}&q={no}",
                            today, today, orderNo).cookie(admin))
                    .andExpect(jsonPath("$.data.counts.all").value(0))
                    .andExpect(jsonPath("$.data.counts.refundFailed").value(1))
                    .andExpect(jsonPath("$.data.totalCount").value(1))
                    .andExpect(jsonPath("$.data.items[0].orderNo").value(orderNo))
                    .andExpect(jsonPath("$.data.items[0].refundFailed").value(true));
            mockMvc.perform(get("/api/admin/orders/{id}", orderId).cookie(admin))
                    .andExpect(jsonPath("$.data.refundFailure.code").value("NOT_AVAILABLE_BANK"))
                    .andExpect(jsonPath("$.data.refundFailure.reason").value("은행 서비스 시간이 아니라 환불하지 못했어요"))
                    .andExpect(jsonPath("$.data.refundFailure.attemptedAt").isNotEmpty())
                    .andExpect(jsonPath("$.data.refundFailure.nextAttemptAt").isNotEmpty());

            retryRefund(admin, orderId).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.refunded").value(false));
            assertThat(refundFailureCount(orderNo)).isEqualTo(2);

            tossCancels(new TossResult.Canceled());
            retryRefund(admin, orderId).andExpect(jsonPath("$.data.refunded").value(true));
            assertStatuses(orderNo, "CANCELED", "CANCELED");
            verify(tossClient, times(3)).cancel(paymentKey, "손님이 주문을 취소했어요");
            mockMvc.perform(get("/api/admin/orders?status=REFUND_FAILED&q={no}", orderNo).cookie(admin))
                    .andExpect(jsonPath("$.data.counts.refundFailed").value(0))
                    .andExpect(jsonPath("$.data.items").isEmpty());
            mockMvc.perform(get("/api/admin/orders/{id}", orderId).cookie(admin))
                    .andExpect(jsonPath("$.data.refundFailure").value(nullValue()));

            // 이미 끝난 환불은 토스를 다시 부르지 않고, 누른 기록도 남기지 않는다
            retryRefund(admin, orderId).andExpect(jsonPath("$.data.refunded").value(true));
            verify(tossClient, times(3)).cancel(any(), any());
            mockMvc.perform(get("/api/admin/audits?type=ORDER&q={no}", orderNo).cookie(admin))
                    .andExpect(jsonPath("$.data.counts.order").value(2))
                    .andExpect(jsonPath("$.data.items[0].actionLabel").value("환불 다시 시도"));
        } finally {
            deleteAdmin(adminId);
        }
    }

    @Test
    void refundRetry_rejectsOrderThatNeedsNoRefund_andOtherRoles() throws Exception {
        String orderNo = paidOrder();
        Long adminId = createAdmin();
        try {
            retryRefund(cookie(adminId, UserRole.ADMIN), orderId(orderNo)).andExpect(status().isConflict());
            retryRefund(cookie(adminId, UserRole.ADMIN), -1).andExpect(status().isNotFound());
            retryRefund(cookie(ownerId, UserRole.OWNER), orderId(orderNo)).andExpect(status().isForbidden());
        } finally {
            deleteAdmin(adminId);
        }

        assertStatuses(orderNo, "PAID", "DONE");
        verify(tossClient, never()).cancel(any(), any());
    }

    /** 손님이 취소했지만 은행 점검으로 환불에 실패한 주문을 만든다. */
    private void failRefund(String orderNo) throws Exception {
        tossCancels(new TossResult.CancelFailed("NOT_AVAILABLE_BANK"));
        cancel(customer, orderNo, "CHANGE_MIND", "").andExpect(status().isOk());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline && refundFailureCount(orderNo) == 0) {
            Thread.sleep(50);
        }
        assertThat(refundFailureCount(orderNo)).isEqualTo(1);
    }

    private int refundFailureCount(String orderNo) {
        return jdbcTemplate.queryForObject("SELECT cancel_failure_count FROM tb_payment WHERE order_id = ?",
                Integer.class, orderId(orderNo));
    }

    /** 환불에 실패한 횟수와 마지막 시도 뒤 지난 시간을 흉내 낸다. */
    private void ageRefund(String orderNo, int failures, int minutes) {
        jdbcTemplate.update("UPDATE tb_payment SET cancel_failure_count = ?, "
                + "cancel_attempted_at = now() - make_interval(mins => ?) WHERE order_id = ?", failures, minutes,
                orderId(orderNo));
    }

    private ResultActions retryRefund(Cookie access, long orderId) throws Exception {
        return mockMvc.perform(post("/api/admin/orders/{id}/refund/retry", orderId).with(csrf()).cookie(access));
    }

    private Long createAdmin() {
        String email = "refund-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long adminId = userService.findCredentialByEmail(email).orElseThrow().userId();
        jdbcTemplate.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", adminId);
        return adminId;
    }

    private void deleteAdmin(Long adminId) {
        jdbcTemplate.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", adminId);
        jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", adminId);
        jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", adminId);
    }

    @Test
    void repeatedRefund_hasOneResult() throws Exception {
        String orderNo = paidOrder();
        tossCancels(new TossResult.Canceled());
        reject(orderNo).andExpect(status().isOk());
        reject(orderNo).andExpect(status().isConflict());
        awaitPaymentStatus(orderNo, "CANCELED");
        String canceledAt = "SELECT canceled_at::text FROM tb_payment WHERE order_id = ?";
        String first = jdbcTemplate.queryForObject(canceledAt, String.class, orderId(orderNo));

        paymentService.refund(orderId(orderNo));

        assertThat(jdbcTemplate.queryForObject(canceledAt, String.class, orderId(orderNo))).isEqualTo(first);
        verify(tossClient, times(1)).cancel(any(), any());
    }

    @Test
    void cancelAndAccept_concurrently_onlyOneWins() throws Exception {
        String orderNo = paidOrder();
        long orderId = orderId(orderNo);
        tossCancels(new TossResult.Canceled());

        // 행을 잠가 두 요청이 모두 PAID를 읽고 저장에서 대기하게 만든 뒤 풀어, 버전 충돌을 확실히 일으킨다
        List<CompletableFuture<MvcResult>> requests = new ArrayList<>();
        transactionTemplate.executeWithoutResult(tx -> {
            jdbcTemplate.queryForList("SELECT 1 FROM tb_order WHERE order_id = ? FOR UPDATE", orderId);
            requests.add(async(() -> cancel(customer, orderNo, "CHANGE_MIND", "").andReturn()));
            requests.add(async(() -> ownerSends(orderNo, "accept", "{\"cookMinutes\":20}").andReturn()));
            awaitBlockedOrderUpdates(jdbcTemplate, 2);
        });
        int canceled = requests.get(0).get(10, TimeUnit.SECONDS).getResponse().getStatus();
        int accepted = requests.get(1).get(10, TimeUnit.SECONDS).getResponse().getStatus();

        assertThat(List.of(canceled, accepted)).containsExactlyInAnyOrder(200, 409);
        if (accepted == 200) {
            assertStatuses(orderNo, "COOKING", "DONE");
            verify(tossClient, never()).cancel(any(), any());
        } else {
            awaitPaymentStatus(orderNo, "CANCELED");
            assertStatuses(orderNo, "CANCELED", "CANCELED");
        }
    }

    /** 결제를 만든 지 지난 시간을 흉내 낸다. */
    private void agePayment(String orderNo, int minutes) {
        jdbcTemplate.update("UPDATE tb_payment SET created_at = now() - make_interval(mins => ?) "
                + "WHERE order_id = (SELECT order_id FROM tb_order WHERE order_no = ?)", minutes, orderNo);
    }

    @Test
    void storeMenuAndQuote_areOpenWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/stores")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.storeId == " + storeId + ")].storeName").value("결제 가게"));
        mockMvc.perform(get("/api/stores/{id}/menus", storeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.menus[0].menuName").value("후라이드"));
        mockMvc.perform(post("/api/orders/quote").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{" + cart(menuId, 2) + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.menuAmount").value(30000))
                .andExpect(jsonPath("$.data.totalAmount").value(33000))
                .andExpect(jsonPath("$.data.orderable").value(true));
        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/orders").cookie(cookie(ownerId, UserRole.OWNER))).andExpect(status().isForbidden());
    }

    @Test
    void createOrder_rejectsChangedAmountSoldOutAndClosedStore() throws Exception {
        createOrder(menuId, 1, 100).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ORDER_AMOUNT_CHANGED"));
        menuService.changeSoldOut(ownerId, menuId, true);
        createOrder(menuId, 1, TOTAL).andExpect(jsonPath("$.error.code").value("CART_CHANGED"));
        storeService.changeOpen(ownerId, false);
        createOrder(menuId, 1, TOTAL).andExpect(jsonPath("$.error.code").value("STORE_CLOSED"));
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_order WHERE store_id = ?", Long.class,
                storeId)).isZero();
    }

    @Test
    void createOrder_belowMinimum_isRejected() throws Exception {
        Long cheap = menuService.createMenu(ownerId, new MenuSaveRequestVo("콜라", null, 2000L, null, null)).menuId();

        createOrder(cheap, 1, 5000).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("MIN_ORDER_AMOUNT"));
    }

    @Test
    void approvedPayment_marksOrderPaid_andShowsOrder() throws Exception {
        String orderNo = createOrder();
        mockMvc.perform(get("/api/orders").cookie(customer)).andExpect(jsonPath("$.data").isEmpty());
        tossConfirms(approved(orderNo, TOTAL));

        confirm(customer, orderNo, TOTAL).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.storeName").value("결제 가게"))
                .andExpect(jsonPath("$.data.paymentMethod").value("카드"));

        assertStatuses(orderNo, "PAID", "DONE");
        mockMvc.perform(get("/api/orders").cookie(customer)).andExpect(jsonPath("$.data[0].orderNo").value(orderNo));
        mockMvc.perform(get("/api/orders/{no}", orderNo).cookie(customer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.address").value("서울 강남구 테헤란로 ****"))
                .andExpect(jsonPath("$.data.phone").value("010-****-5678"));
        mockMvc.perform(get("/api/owner/orders").cookie(cookie(ownerId, UserRole.OWNER)))
                .andExpect(jsonPath("$.data.newOrders[0].orderNo").value(orderNo));
    }

    @Test
    void tamperedAmount_neverReachesToss() throws Exception {
        String orderNo = createOrder();

        confirm(customer, orderNo, 100).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("PAYMENT_AMOUNT_MISMATCH"));

        verify(tossClient, never()).confirm(any(), any(), anyLong());
        assertStatuses(orderNo, "PAYMENT_PENDING", null);
    }

    @Test
    void otherCustomersOrder_isNotFound() throws Exception {
        String orderNo = createOrder();
        Long otherId = createCustomer();
        try {
            Cookie other = cookie(otherId, UserRole.CUSTOMER);
            confirm(other, orderNo, TOTAL).andExpect(status().isNotFound());
            mockMvc.perform(get("/api/orders/{no}", orderNo).cookie(other)).andExpect(status().isNotFound());
        } finally {
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", otherId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", otherId);
        }
    }

    @Test
    void rejectedPayment_failsOrder_withFriendlyReason() throws Exception {
        String orderNo = createOrder();
        tossConfirms(new TossResult.Rejected("REJECT_CARD_PAYMENT"));

        confirm(customer, orderNo, TOTAL).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.failureMessage").value("한도나 잔액이 부족해요. 다른 결제 수단으로 결제해 주세요"));

        assertStatuses(orderNo, "FAILED", "FAILED");
    }

    @Test
    void unknownResult_staysConfirming_thenRecheckApproves() throws Exception {
        String orderNo = createOrder();
        tossConfirms(new TossResult.Unknown());
        when(tossClient.find(paymentKey)).thenReturn(approved(orderNo, TOTAL));

        confirm(customer, orderNo, TOTAL).andExpect(jsonPath("$.data.status").value("CONFIRMING"));
        assertStatuses(orderNo, "PAYMENT_PENDING", "CONFIRMING");
        mockMvc.perform(get("/api/orders").cookie(customer)).andExpect(jsonPath("$.data[0].orderNo").value(orderNo));

        confirm(customer, orderNo, TOTAL).andExpect(jsonPath("$.data.status").value("DONE"));
        assertStatuses(orderNo, "PAID", "DONE");
        verify(tossClient, times(1)).confirm(any(), any(), anyLong());
    }

    /** 방금 확인한 결제는 더 늦게 만든 결제보다 뒤로 간다. */
    @Test
    void recheck_goesThroughLeastRecentlyCheckedFirst() throws Exception {
        String first = createOrder();
        tossConfirms(new TossResult.Unknown());
        when(tossClient.find(anyString())).thenReturn(new TossResult.Unknown());
        confirm(customer, first, TOTAL).andExpect(jsonPath("$.data.status").value("CONFIRMING"));
        agePayment(first, 20);

        paymentService.settleUnfinished();

        String second = createOrder();
        jdbcTemplate.update("INSERT INTO tb_payment (order_id, payment_key, payment_amount, payment_status, created_at) "
                + "VALUES (?, ?, ?, 'CONFIRMING', now() - interval '10 minutes')", orderId(second),
                "test-key-" + UUID.randomUUID(), TOTAL);
        assertThat(paymentMapper.findUnconfirmedOrderIds(OffsetDateTime.now().minusMinutes(1), 1000))
                .containsSubsequence(orderId(second), orderId(first));
    }

    @Test
    void approvalFoundTooLate_isCanceled() throws Exception {
        String orderNo = createOrder();
        tossConfirms(new TossResult.Unknown());
        when(tossClient.find(paymentKey)).thenReturn(approved(orderNo, TOTAL));
        when(tossClient.cancel(eq(paymentKey), anyString())).thenReturn(new TossResult.Canceled());
        confirm(customer, orderNo, TOTAL);
        agePayment(orderNo, 11);

        paymentService.settleUnfinished();

        assertStatuses(orderNo, "FAILED", "CANCELED");
    }

    @Test
    void failedCancel_isRetriedByScheduler() throws Exception {
        String orderNo = createOrder();
        // 토스가 승인한 금액이 주문 금액과 다르다
        tossConfirms(approved(orderNo, 100));
        when(tossClient.cancel(eq(paymentKey), anyString())).thenReturn(new TossResult.CancelFailed("NO_RESPONSE"));

        confirm(customer, orderNo, TOTAL).andExpect(jsonPath("$.data.status").value("CANCEL_PENDING"));
        assertStatuses(orderNo, "FAILED", "CANCEL_PENDING");

        when(tossClient.find(paymentKey)).thenReturn(approved(orderNo, 100));
        when(tossClient.cancel(eq(paymentKey), anyString())).thenReturn(new TossResult.Canceled());
        agePayment(orderNo, 2);
        ageRefund(orderNo, 1, 2);
        paymentService.settleUnfinished();

        assertStatuses(orderNo, "FAILED", "CANCELED");
    }

    @Test
    void abandonedOrder_expires_andCannotBePaidLater() throws Exception {
        String orderNo = createOrder();
        jdbcTemplate.update("UPDATE tb_order SET created_at = now() - interval '31 minutes' WHERE order_no = ?", orderNo);

        paymentService.expireAbandonedOrders();

        assertStatuses(orderNo, "FAILED", null);
        confirm(customer, orderNo, TOTAL).andExpect(jsonPath("$.data.status").value("FAILED"));
        verify(tossClient, never()).confirm(any(), any(), anyLong());
    }

    @Test
    void concurrentConfirms_requestApprovalOnce() throws Exception {
        String orderNo = createOrder();
        when(tossClient.confirm(anyString(), anyString(), anyLong())).thenAnswer(call -> {
            Thread.sleep(200);
            return approved(orderNo, TOTAL);
        });
        when(tossClient.find(paymentKey)).thenReturn(new TossResult.Unknown());

        List<CompletableFuture<Integer>> calls = IntStream.range(0, 5)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    try {
                        return confirm(customer, orderNo, TOTAL).andReturn().getResponse().getStatus();
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }))
                .toList();
        for (CompletableFuture<Integer> call : calls) {
            assertThat(call.get(10, TimeUnit.SECONDS)).isEqualTo(200);
        }

        verify(tossClient, times(1)).confirm(any(), any(), anyLong());
        assertStatuses(orderNo, "PAID", "DONE");
    }
}
