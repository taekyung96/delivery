package com.delivery.payment;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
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
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @MockitoBean
    private TossClient tossClient;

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
        when(tossClient.cancel(eq(paymentKey), anyString())).thenReturn(new TossResult.Unknown());

        confirm(customer, orderNo, TOTAL).andExpect(jsonPath("$.data.status").value("CANCEL_PENDING"));
        assertStatuses(orderNo, "FAILED", "CANCEL_PENDING");

        when(tossClient.find(paymentKey)).thenReturn(approved(orderNo, 100));
        when(tossClient.cancel(eq(paymentKey), anyString())).thenReturn(new TossResult.Canceled());
        agePayment(orderNo, 2);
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
