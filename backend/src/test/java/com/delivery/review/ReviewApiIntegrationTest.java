package com.delivery.review;

import com.delivery.auth.jwt.JwtProvider;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static com.delivery.support.ConcurrentRequests.async;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 손님 리뷰 API를 실제 DB와 보안 설정으로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class ReviewApiIntegrationTest {

    private static final String REVIEWS = "/api/my/reviews";
    private static final String CONTENT = "겉은 바삭하고 속은 촉촉해요";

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

    private Long ownerId;
    private Long customerId;
    private Long otherId;
    private Long storeId;
    private Long menuId;
    private Cookie customer;
    private Cookie other;

    @BeforeEach
    void setUp() {
        ownerId = userService.createOwnerWithPassword("review-" + UUID.randomUUID() + "@test.com", "OwnerPass1!",
                "사장님").userId();
        storeId = storeService.saveMyStore(ownerId, new StoreSaveRequestVo("리뷰 가게", Set.of("CHICKEN"), 10000L, 3000L))
                .storeId();
        menuId = menuService.createMenu(ownerId, new MenuSaveRequestVo("후라이드", null, 15000L, null, null)).menuId();
        customerId = createCustomer("배고픈고양이");
        otherId = createCustomer("야식요정");
        customer = cookie(customerId);
        other = cookie(otherId);
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM tb_review WHERE store_id = ?", storeId);
        jdbcTemplate.update("DELETE FROM tb_order_item WHERE order_id IN "
                + "(SELECT order_id FROM tb_order WHERE store_id = ?)", storeId);
        for (String table : List.of("tb_order", "tb_menu", "tb_store_category", "tb_store")) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE store_id = ?", storeId);
        }
        List.of(ownerId, customerId, otherId).forEach(userId -> {
            for (String table : List.of("tb_idempotency_key", "tb_social_account", "tb_user_password_history",
                    "tb_user")) {
                jdbcTemplate.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
            }
        });
    }

    @Test
    void write_movesOrderFromWritableToMine_andShowsInStore() throws Exception {
        String orderNo = completedOrder(customerId, Duration.ofDays(1));
        mockMvc.perform(get(REVIEWS + "/writable").cookie(customer))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].orderNo").value(orderNo))
                .andExpect(jsonPath("$.data[0].storeName").value("리뷰 가게"))
                .andExpect(jsonPath("$.data[0].itemSummary").value("후라이드 2개"));

        write(customer, orderNo, 4, "  " + CONTENT + " ").andExpect(status().isOk());

        mockMvc.perform(get(REVIEWS + "/writable").cookie(customer)).andExpect(jsonPath("$.data").isEmpty());
        mockMvc.perform(get(REVIEWS).cookie(customer))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.items[0].rating").value(4))
                .andExpect(jsonPath("$.data.items[0].content").value(CONTENT));
        mockMvc.perform(get("/api/my").cookie(customer)).andExpect(jsonPath("$.data.reviewCount").value(1));
        // 로그인하지 않아도 본다
        mockMvc.perform(get("/api/stores/{id}/reviews", storeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].userName").value("배**"))
                .andExpect(jsonPath("$.data.items[0].itemSummary").value("후라이드 2개"))
                .andExpect(jsonPath("$.data.items[0].orderNo").doesNotExist());
    }

    @Test
    void write_onlyWithin7DaysAfterCompletion() throws Exception {
        write(customer, completedOrder(customerId, Duration.ofDays(7).minusMinutes(5)), 5, CONTENT)
                .andExpect(status().isOk());
        write(customer, completedOrder(customerId, Duration.ofDays(7).plusMinutes(5)), 5, CONTENT)
                .andExpect(status().isConflict());
    }

    @Test
    void write_rejectsUnfinishedTestAndOthersOrders() throws Exception {
        String cooking = completedOrder(customerId, Duration.ZERO);
        jdbcTemplate.update("UPDATE tb_order SET order_status = 'COOKING', completed_at = NULL WHERE order_no = ?",
                cooking);
        String test = completedOrder(customerId, Duration.ZERO);
        jdbcTemplate.update("UPDATE tb_order SET test_order_yn = 'Y' WHERE order_no = ?", test);

        for (String orderNo : List.of(cooking, test, completedOrder(otherId, Duration.ZERO), "NONE")) {
            write(customer, orderNo, 5, CONTENT).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("REVIEW_NOT_WRITABLE"));
        }
    }

    @ParameterizedTest
    @CsvSource({"0,10", "6,10", "5,9", "5,501"})
    void write_rejectsInvalidRatingOrLength(int rating, int length) throws Exception {
        write(customer, completedOrder(customerId, Duration.ZERO), rating, "가".repeat(length))
                .andExpect(status().isBadRequest());
    }

    @Test
    void write_concurrently_savesOnce() throws Exception {
        String orderNo = completedOrder(customerId, Duration.ZERO);

        List<CompletableFuture<MvcResult>> requests = IntStream.range(0, 4)
                .mapToObj(i -> async(() -> write(customer, orderNo, 5, CONTENT).andReturn())).toList();
        List<Integer> statuses = requests.stream().map(r -> r.join().getResponse().getStatus()).toList();

        assertThat(statuses).containsOnly(200, 409).containsOnlyOnce(200);
    }

    @Test
    void changeAndDelete_onlyByWriter_andCannotWriteAgain() throws Exception {
        String orderNo = completedOrder(customerId, Duration.ZERO);
        long id = reviewId(write(customer, orderNo, 5, CONTENT));
        String changed = "{\"rating\":2,\"content\":\"다시 먹어 보니 조금 짜요\"}";

        send(put(REVIEWS + "/{id}", id), other, changed).andExpect(status().isNotFound());
        mockMvc.perform(get(REVIEWS + "/{id}", id).cookie(other)).andExpect(status().isNotFound());
        mockMvc.perform(delete(REVIEWS + "/{id}", id).cookie(other).with(csrf())).andExpect(status().isNotFound());

        send(put(REVIEWS + "/{id}", id), customer, changed).andExpect(status().isOk());
        mockMvc.perform(get(REVIEWS + "/{id}", id).cookie(customer))
                .andExpect(jsonPath("$.data.rating").value(2))
                .andExpect(jsonPath("$.data.content").value("다시 먹어 보니 조금 짜요"));

        mockMvc.perform(delete(REVIEWS + "/{id}", id).cookie(customer).with(csrf())).andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForMap("SELECT use_yn, review_content FROM tb_review WHERE review_id = ?", id))
                .containsEntry("use_yn", "N").containsEntry("review_content", null);
        mockMvc.perform(get(REVIEWS).cookie(customer)).andExpect(jsonPath("$.data.totalCount").value(0));
        write(customer, orderNo, 5, CONTENT).andExpect(status().isConflict());
        storeRating().andExpect(jsonPath("$.data.reviewCount").value(0))
                .andExpect(jsonPath("$.data.averageRating").value(nullValue()));
    }

    @Test
    void store_showsRoundedAverageAndCountsPerRating() throws Exception {
        for (int rating : List.of(5, 5, 4)) {
            write(customer, completedOrder(customerId, Duration.ZERO), rating, CONTENT).andExpect(status().isOk());
        }

        storeRating().andExpect(jsonPath("$.data.averageRating").value(4.7))
                .andExpect(jsonPath("$.data.reviewCount").value(3))
                .andExpect(jsonPath("$.data.storeName").value("리뷰 가게"));
        mockMvc.perform(get("/api/stores"))
                .andExpect(jsonPath("$.data[?(@.storeId == " + storeId + ")].averageRating").value(4.7));
        mockMvc.perform(get("/api/stores/{id}/reviews", storeId))
                .andExpect(jsonPath("$.data.counts.averageRating").value(4.7))
                .andExpect(jsonPath("$.data.counts.ratingCounts['5']").value(2))
                .andExpect(jsonPath("$.data.counts.ratingCounts['4']").value(1))
                .andExpect(jsonPath("$.data.counts.ratingCounts['1']").value(0))
                .andExpect(jsonPath("$.data.items[0].rating").value(4));
        mockMvc.perform(get("/api/stores/{id}/reviews", storeId).param("page", "1"))
                .andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.totalCount").value(3));
    }

    private ResultActions storeRating() throws Exception {
        return mockMvc.perform(get("/api/stores/{id}", storeId)).andExpect(status().isOk());
    }

    /** ago 전에 조리 완료된 주문. */
    private String completedOrder(Long userId, Duration ago) {
        String orderNo = "RV-" + UUID.randomUUID().toString().substring(0, 20);
        Long orderId = jdbcTemplate.queryForObject("""
                INSERT INTO tb_order (order_no, user_id, store_id, menu_amount, delivery_fee, total_amount,
                                      order_status, receiver_phone_enc, delivery_address_enc, paid_at, completed_at)
                VALUES (?, ?, ?, 30000, 3000, 33000, 'COMPLETED', 'v1:test', 'v1:test', now(), ?)
                RETURNING order_id
                """, Long.class, orderNo, userId, storeId, OffsetDateTime.now().minus(ago));
        jdbcTemplate.update("""
                INSERT INTO tb_order_item (order_id, menu_id, menu_name, unit_price, quantity)
                VALUES (?, ?, '후라이드', 15000, 2)
                """, orderId, menuId);
        return orderNo;
    }

    private ResultActions write(Cookie cookie, String orderNo, int rating, String content) throws Exception {
        return send(post(REVIEWS), cookie, """
                {"orderNo":"%s","rating":%d,"content":"%s"}""".formatted(orderNo, rating, content));
    }

    private long reviewId(ResultActions result) throws Exception {
        String json = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.data.reviewId")).longValue();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie, String body) throws Exception {
        return mockMvc.perform(request.cookie(cookie).with(csrf()).header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long createCustomer(String userName) {
        return userService.registerSocialCustomer(SocialProvider.KAKAO, "review-" + UUID.randomUUID(), userName);
    }

    private Cookie cookie(Long userId) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, UserRole.CUSTOMER, false));
    }
}
