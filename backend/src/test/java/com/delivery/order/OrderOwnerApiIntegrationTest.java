package com.delivery.order;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.config.ClockConfig;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사장님 주문 API를 실제 DB·보안 설정으로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class OrderOwnerApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private StoreService storeService;

    @Autowired
    private MenuService menuService;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            String myStores = "SELECT store_id FROM tb_store WHERE owner_user_id = ?";
            jdbcTemplate.update("DELETE FROM tb_order_item WHERE order_id IN "
                    + "(SELECT order_id FROM tb_order WHERE store_id IN (" + myStores + "))", userId);
            jdbcTemplate.update("DELETE FROM tb_order WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN "
                    + "(SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private Long createOwner() {
        String email = "order-owner-" + UUID.randomUUID() + "@test.com";
        Long userId = userService.createOwnerWithPassword(email, "OwnerPass1!", "사장님").userId();
        createdUserIds.add(userId);
        return userId;
    }

    private Long createOwnerWithStore() {
        Long ownerId = createOwner();
        storeService.saveMyStore(ownerId, new StoreSaveRequestVo("가게", Set.of("CHICKEN"), 0L, 3000L));
        return ownerId;
    }

    private Cookie ownerWithMenu() {
        Long ownerId = createOwnerWithStore();
        menuService.createMenu(ownerId, new MenuSaveRequestVo("후라이드", null, 15000L, null, null));
        return cookie(ownerId, UserRole.OWNER);
    }

    private Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    private ResultActions send(Cookie access, String path, String body, String key) throws Exception {
        var request = post(path).with(csrf()).cookie(access).header("Idempotency-Key", key);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private ResultActions send(Cookie access, String path, String body) throws Exception {
        return send(access, path, body, UUID.randomUUID().toString());
    }

    private long createTestOrder(Cookie access) throws Exception {
        MvcResult result = send(access, "/api/owner/orders/test", null)
                .andExpect(status().isOk())
                .andReturn();
        Number orderId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.orderId");
        return orderId.longValue();
    }

    private ResultActions accept(Cookie access, long orderId, int minutes) throws Exception {
        return send(access, "/api/owner/orders/" + orderId + "/accept", "{\"cookMinutes\":" + minutes + "}");
    }

    private ResultActions reject(Cookie access, long orderId, String reasonCode) throws Exception {
        return send(access, "/api/owner/orders/" + orderId + "/reject", "{\"reasonCode\":\"" + reasonCode + "\"}");
    }

    private ResultActions complete(Cookie access, long orderId) throws Exception {
        return send(access, "/api/owner/orders/" + orderId + "/complete", null);
    }

    private ResultActions board(Cookie access) throws Exception {
        return mockMvc.perform(get("/api/owner/orders").cookie(access)).andExpect(status().isOk());
    }

    @Test
    void testOrder_thenAcceptAndComplete() throws Exception {
        Cookie access = ownerWithMenu();
        long orderId = createTestOrder(access);

        board(access)
                .andExpect(jsonPath("$.data.newOrders[0].orderId").value(orderId))
                .andExpect(jsonPath("$.data.newOrders[0].statusLabel").value("새 주문"))
                .andExpect(jsonPath("$.data.newOrders[0].itemSummary").value("후라이드 1"))
                .andExpect(jsonPath("$.data.newOrders[0].totalAmount").value(18000))
                .andExpect(jsonPath("$.data.newOrders[0].address").value("테스트시 연습구 가짜로 000 · 테스트 주문용 주소"))
                .andExpect(jsonPath("$.data.newOrders[0].requestMemo").value("테스트 주문이에요"))
                .andExpect(jsonPath("$.data.defaultCookMinutes").value(30))
                .andExpect(jsonPath("$.data.hasAnyOrder").value(true));

        accept(access, orderId, 40)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COOKING"))
                .andExpect(jsonPath("$.data.expectedCookMinutes").value(40))
                .andExpect(jsonPath("$.data.acceptedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.phone").value("010-****-0000"))
                .andExpect(jsonPath("$.data.items[0].lineAmount").value(15000))
                .andExpect(jsonPath("$.data.deliveryFee").value(3000));
        board(access)
                .andExpect(jsonPath("$.data.cookingOrders[0].orderId").value(orderId))
                .andExpect(jsonPath("$.data.defaultCookMinutes").value(40));

        complete(access, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusLabel").value("조리 완료"))
                .andExpect(jsonPath("$.data.finishedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.address").value("테스트시 연습구 가짜로 ****"));
        board(access)
                .andExpect(jsonPath("$.data.cookingOrders.length()").value(0))
                .andExpect(jsonPath("$.data.doneOrders[0].address").value("테스트시 연습구 가짜로 ****"));
        complete(access, orderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ORDER_ALREADY_CHANGED"));
    }

    @Test
    void itemSummary_multipleItems_joinedByMiddleDot() throws Exception {
        Cookie access = ownerWithMenu();
        long orderId = createTestOrder(access);
        jdbcTemplate.update("""
                INSERT INTO tb_order_item (order_id, menu_id, menu_name, unit_price, quantity)
                SELECT order_id, menu_id, '치즈볼', 0, 2 FROM tb_order_item WHERE order_id = ?
                """, orderId);

        board(access).andExpect(jsonPath("$.data.newOrders[0].itemSummary").value("후라이드 1 · 치즈볼 2"));
    }

    @Test
    void reject_masksAddressAndShowsReason() throws Exception {
        Cookie access = ownerWithMenu();
        long orderId = createTestOrder(access);

        reject(access, orderId, "OUT_OF_STOCK")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELED"))
                .andExpect(jsonPath("$.data.statusLabel").value("거절됨"))
                .andExpect(jsonPath("$.data.cancelReasonLabel").value("재료 소진"))
                .andExpect(jsonPath("$.data.address").value("테스트시 연습구 가짜로 ****"));
        mockMvc.perform(get("/api/owner/orders/" + orderId).cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cancelReasonLabel").value("재료 소진"));
        board(access)
                .andExpect(jsonPath("$.data.newOrders.length()").value(0))
                .andExpect(jsonPath("$.data.doneOrders[0].statusLabel").value("거절됨"));
        accept(access, orderId, 30).andExpect(status().isConflict());
    }

    @Test
    void reject_unknownReason_rejected() throws Exception {
        Cookie access = ownerWithMenu();
        long orderId = createTestOrder(access);

        reject(access, orderId, "CHANGE_MIND")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 15, 70})
    void accept_invalidCookMinutes_rejected(int minutes) throws Exception {
        Cookie access = ownerWithMenu();
        long orderId = createTestOrder(access);

        accept(access, orderId, minutes)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
    }

    @Test
    void doneOrders_onlyKoreanToday_withoutSystemCanceled() throws Exception {
        Cookie access = ownerWithMenu();
        long yesterday = createTestOrder(access);
        long midnight = createTestOrder(access);
        long system = createTestOrder(access);
        for (long orderId : List.of(yesterday, midnight, system)) {
            reject(access, orderId, "TOO_BUSY").andExpect(status().isOk());
        }
        OffsetDateTime todayStart = LocalDate.now(ClockConfig.SERVICE_ZONE)
                .atStartOfDay(ClockConfig.SERVICE_ZONE).toOffsetDateTime();
        String moveCanceledAt = "UPDATE tb_order SET canceled_at = ? WHERE order_id = ?";
        jdbcTemplate.update(moveCanceledAt, todayStart.minusSeconds(1), yesterday);
        jdbcTemplate.update(moveCanceledAt, todayStart, midnight);
        jdbcTemplate.update("UPDATE tb_order SET canceled_by = 'SYSTEM' WHERE order_id = ?", system);

        board(access)
                .andExpect(jsonPath("$.data.doneOrders.length()").value(1))
                .andExpect(jsonPath("$.data.doneOrders[0].orderId").value(midnight));
        mockMvc.perform(get("/api/owner/orders/" + system).cookie(access))
                .andExpect(status().isNotFound());
    }

    @Test
    void newOrders_newestFirst() throws Exception {
        Cookie access = ownerWithMenu();
        long first = createTestOrder(access);
        long second = createTestOrder(access);

        board(access)
                .andExpect(jsonPath("$.data.newOrders[0].orderId").value(second))
                .andExpect(jsonPath("$.data.newOrders[1].orderId").value(first));
    }

    @Test
    void otherOwnersOrder_returnsOrderNotFound() throws Exception {
        long orderId = createTestOrder(ownerWithMenu());
        Cookie other = ownerWithMenu();

        mockMvc.perform(get("/api/owner/orders/" + orderId).cookie(other))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("ORDER_NOT_FOUND"));
        accept(other, orderId, 30).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("ORDER_NOT_FOUND"));
        reject(other, orderId, "TOO_BUSY").andExpect(status().isNotFound());
        complete(other, orderId).andExpect(status().isNotFound());
        board(other).andExpect(jsonPath("$.data.newOrders.length()").value(0));
    }

    @Test
    void noStore_emptyBoardAndStoreNotFound() throws Exception {
        Cookie access = cookie(createOwner(), UserRole.OWNER);

        board(access)
                .andExpect(jsonPath("$.data.newOrders.length()").value(0))
                .andExpect(jsonPath("$.data.cookingOrders.length()").value(0))
                .andExpect(jsonPath("$.data.doneOrders.length()").value(0))
                .andExpect(jsonPath("$.data.defaultCookMinutes").value(30))
                .andExpect(jsonPath("$.data.hasAnyOrder").value(false));
        mockMvc.perform(get("/api/owner/orders/1").cookie(access))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORE_NOT_FOUND"));
        send(access, "/api/owner/orders/test", null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORE_NOT_FOUND"));
    }

    @Test
    void testOrder_noSellableMenu_rejected() throws Exception {
        Long ownerId = createOwnerWithStore();
        Cookie access = cookie(ownerId, UserRole.OWNER);
        Long menuId = menuService.createMenu(ownerId, new MenuSaveRequestVo("품절 메뉴", null, 1000L, null, null)).menuId();
        menuService.changeSoldOut(ownerId, menuId, true);

        send(access, "/api/owner/orders/test", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
        board(access).andExpect(jsonPath("$.data.hasAnyOrder").value(false));
    }

    @Test
    void testOrder_sameIdempotencyKey_createsOneOrder() throws Exception {
        Cookie access = ownerWithMenu();
        String key = UUID.randomUUID().toString();

        String first = send(access, "/api/owner/orders/test", null, key)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String second = send(access, "/api/owner/orders/test", null, key)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(second).isEqualTo(first);
        board(access).andExpect(jsonPath("$.data.newOrders.length()").value(1));
    }

    @Test
    void acceptAndReject_concurrently_onlyOneWins() throws Exception {
        Cookie access = ownerWithMenu();
        long orderId = createTestOrder(access);

        // 행을 잠가 두 요청이 모두 PAID를 읽고 저장에서 대기하게 만든 뒤 풀어, 버전 충돌을 확실히 일으킨다
        List<CompletableFuture<MvcResult>> requests = new ArrayList<>();
        transactionTemplate.executeWithoutResult(tx -> {
            jdbcTemplate.queryForList("SELECT 1 FROM tb_order WHERE order_id = ? FOR UPDATE", orderId);
            requests.add(async(() -> accept(access, orderId, 30).andReturn()));
            requests.add(async(() -> reject(access, orderId, "TOO_BUSY").andReturn()));
            awaitBlockedUpdates(2);
        });
        MvcResult accepted = requests.get(0).get(10, TimeUnit.SECONDS);
        MvcResult rejected = requests.get(1).get(10, TimeUnit.SECONDS);

        int acceptStatus = accepted.getResponse().getStatus();
        assertThat(List.of(acceptStatus, rejected.getResponse().getStatus())).containsExactlyInAnyOrder(200, 409);
        MvcResult loser = acceptStatus == 409 ? accepted : rejected;
        assertThat((String) JsonPath.read(loser.getResponse().getContentAsString(), "$.error.code"))
                .isEqualTo("ORDER_ALREADY_CHANGED");
        assertThat(jdbcTemplate.queryForObject("SELECT order_status FROM tb_order WHERE order_id = ?",
                String.class, orderId)).isEqualTo(acceptStatus == 200 ? "COOKING" : "CANCELED");
    }

    private interface Request {
        MvcResult perform() throws Exception;
    }

    private static CompletableFuture<MvcResult> async(Request request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return request.perform();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** tb_order UPDATE가 잠금을 기다리는 세션이 count개가 될 때까지 기다린다. */
    private void awaitBlockedUpdates(int count) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            // pg_stat_activity는 트랜잭션 안에서 처음 읽은 값을 유지하므로 매번 비운다
            jdbcTemplate.execute("SELECT pg_stat_clear_snapshot()");
            Integer blocked = jdbcTemplate.queryForObject("""
                    SELECT count(*) FROM pg_stat_activity
                    WHERE datname = current_database() AND wait_event_type = 'Lock'
                      AND query ILIKE 'update tb_order %'
                    """, Integer.class);
            if (blocked != null && blocked >= count) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("두 요청이 저장 대기 상태가 되지 않았어요");
    }

    @Test
    void customerAdminAnonymous_cannotAccess() throws Exception {
        Long customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-" + UUID.randomUUID(),
                "손님");
        createdUserIds.add(customerId);
        String email = "order-admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long adminId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(adminId);

        mockMvc.perform(get("/api/owner/orders").cookie(cookie(customerId, UserRole.CUSTOMER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/owner/orders").cookie(cookie(adminId, UserRole.ADMIN)))
                .andExpect(status().isForbidden());
        send(cookie(customerId, UserRole.CUSTOMER), "/api/owner/orders/test", null)
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/owner/orders")).andExpect(status().isUnauthorized());
    }
}
