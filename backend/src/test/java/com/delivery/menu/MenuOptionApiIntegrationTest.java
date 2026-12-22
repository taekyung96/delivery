package com.delivery.menu;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.Cookie;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 메뉴 옵션 저장·품절과 주문 옵션 복사(ADR 0030)를 실제 DB로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class MenuOptionApiIntegrationTest {

    /** 필수 "맛"(순한맛 0원, 매운맛 500원) + 선택 "추가 토핑"(치즈 가루 1000원). */
    private static final String GROUPS = """
            [{"optionGroupName":"맛","required":true,"maxSelectCount":1,"options":[
                {"optionName":"순한맛","extraAmount":0},{"optionName":"매운맛","extraAmount":500}]},
             {"optionGroupName":"추가 토핑","required":false,"maxSelectCount":1,"options":[
                {"optionName":"치즈 가루","extraAmount":1000}]}]""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private StoreService storeService;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            String stores = "SELECT store_id FROM tb_store WHERE owner_user_id = ?";
            String items = "SELECT order_item_id FROM tb_order_item WHERE order_id IN "
                    + "(SELECT order_id FROM tb_order WHERE store_id IN (" + stores + "))";
            String menus = "SELECT menu_id FROM tb_menu WHERE store_id IN (" + stores + ")";
            jdbcTemplate.update("DELETE FROM tb_order_item_option WHERE order_item_id IN (" + items + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_order_item WHERE order_item_id IN (" + items + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_order WHERE store_id IN (" + stores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_menu_option WHERE menu_option_group_id IN "
                    + "(SELECT menu_option_group_id FROM tb_menu_option_group WHERE menu_id IN (" + menus + "))",
                    userId);
            jdbcTemplate.update("DELETE FROM tb_menu_option_group WHERE menu_id IN (" + menus + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id IN (" + stores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN (" + stores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private Cookie owner() {
        Long userId = userService
                .createOwnerWithPassword("option-owner-" + UUID.randomUUID() + "@test.com", "OwnerPass1!", "사장님")
                .userId();
        createdUserIds.add(userId);
        storeService.saveMyStore(userId, new StoreSaveRequestVo("가게", Set.of("CHICKEN"), 0L, 3000L));
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, UserRole.OWNER, false));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Cookie access, String body) throws Exception {
        return mockMvc.perform(request.with(csrf()).cookie(access)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String menuBody(String optionGroups) {
        return "{\"menuName\":\"양념치킨\",\"menuPrice\":18000,\"optionGroups\":" + optionGroups + "}";
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private String createMenu(Cookie access, String optionGroups) throws Exception {
        return body(send(post("/api/owner/menus"), access, menuBody(optionGroups)).andExpect(status().isOk()));
    }

    private ResultActions save(Cookie access, long menuId, String optionGroups) throws Exception {
        return send(put("/api/owner/menus/" + menuId), access, menuBody(optionGroups));
    }

    private ResultActions list(Cookie access) throws Exception {
        return mockMvc.perform(get("/api/owner/menus").cookie(access)).andExpect(status().isOk());
    }

    private static long id(String json, String path) {
        return ((Number) JsonPath.read(json, path)).longValue();
    }

    private ResultActions soldOut(Cookie access, long optionId, boolean soldOut) throws Exception {
        return send(patch("/api/owner/menus/options/" + optionId + "/sold-out"), access,
                "{\"soldOut\":" + soldOut + "}");
    }

    @Test
    void save_addsUpdatesDeletesAndReorders_keepingSoldOut() throws Exception {
        Cookie access = owner();
        String created = createMenu(access, GROUPS);
        long menuId = id(created, "$.data.menuId");
        long taste = id(created, "$.data.optionGroups[0].menuOptionGroupId");
        long mild = id(created, "$.data.optionGroups[0].options[0].menuOptionId");
        long hot = id(created, "$.data.optionGroups[0].options[1].menuOptionId");
        soldOut(access, mild, true).andExpect(status().isOk()).andExpect(jsonPath("$.data.soldOut").value(true));

        save(access, menuId, """
                [{"optionGroupName":"음료","required":false,"maxSelectCount":1,"options":[
                    {"optionName":"콜라","extraAmount":2000}]},
                 {"menuOptionGroupId":%d,"optionGroupName":"매운 정도","required":true,"maxSelectCount":2,"options":[
                    {"menuOptionId":%d,"optionName":"아주 매운맛","extraAmount":700},
                    {"menuOptionId":%d,"optionName":"순한맛","extraAmount":0}]}]""".formatted(taste, hot, mild))
                .andExpect(status().isOk());

        list(access)
                .andExpect(jsonPath("$.data[0].optionGroups.length()").value(2))
                .andExpect(jsonPath("$.data[0].optionGroups[0].optionGroupName").value("음료"))
                .andExpect(jsonPath("$.data[0].optionGroups[1].menuOptionGroupId").value((int) taste))
                .andExpect(jsonPath("$.data[0].optionGroups[1].optionGroupName").value("매운 정도"))
                .andExpect(jsonPath("$.data[0].optionGroups[1].maxSelectCount").value(2))
                .andExpect(jsonPath("$.data[0].optionGroups[1].options[0].menuOptionId").value((int) hot))
                .andExpect(jsonPath("$.data[0].optionGroups[1].options[0].extraAmount").value(700))
                .andExpect(jsonPath("$.data[0].optionGroups[1].options[1].menuOptionId").value((int) mild))
                .andExpect(jsonPath("$.data[0].optionGroups[1].options[1].soldOut").value(true));
    }

    @Test
    void save_nullKeepsOptions_emptyRemovesAll() throws Exception {
        Cookie access = owner();
        long menuId = id(createMenu(access, GROUPS), "$.data.menuId");

        save(access, menuId, "null").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.optionGroups.length()").value(2));
        save(access, menuId, "[]").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.optionGroups.length()").value(0));
        list(access).andExpect(jsonPath("$.data[0].optionGroups.length()").value(0));
    }

    @Test
    void save_invalidOptions_rejectedAndNothingChanges() throws Exception {
        Cookie access = owner();
        long menuId = id(createMenu(access, GROUPS), "$.data.menuId");
        String group = "{\"optionGroupName\":\"%s\",\"required\":false,\"maxSelectCount\":%d,\"options\":[%s]}";
        String option = "{\"optionName\":\"%s\",\"extraAmount\":%d}";
        String a = option.formatted("가", 0);
        List<String> invalid = new ArrayList<>(List.of(
                "[" + group.formatted("맛", 1, a) + "," + group.formatted(" 맛 ", 1, a) + "]",
                "[" + group.formatted("맛", 1, a + "," + a) + "]",
                "[" + group.formatted("맛", 2, a) + "]",
                "[" + group.formatted("맛", 0, a) + "]",
                "[" + group.formatted("맛", 1, "") + "]",
                "[" + group.formatted("  ", 1, a) + "]",
                "[" + group.formatted("가".repeat(31), 1, a) + "]",
                "[" + group.formatted("맛", 1, option.formatted("가", -1)) + "]",
                "[" + group.formatted("맛", 1, option.formatted("가", 1_000_001)) + "]"));
        List<String> eleven = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            eleven.add(group.formatted("그룹" + i, 1, a));
        }
        invalid.add("[" + String.join(",", eleven) + "]");

        for (String groups : invalid) {
            save(access, menuId, groups).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
        }
        list(access).andExpect(jsonPath("$.data[0].optionGroups.length()").value(2))
                .andExpect(jsonPath("$.data[0].optionGroups[0].options.length()").value(2));
    }

    @Test
    void foreignIds_rejected() throws Exception {
        Cookie access = owner();
        String mine = createMenu(access, GROUPS);
        long menuId = id(mine, "$.data.menuId");
        long taste = id(mine, "$.data.optionGroups[0].menuOptionGroupId");
        long topping = id(mine, "$.data.optionGroups[1].menuOptionGroupId");
        long mild = id(mine, "$.data.optionGroups[0].options[0].menuOptionId");
        Cookie other = owner();
        String theirs = createMenu(other, GROUPS);
        long theirGroup = id(theirs, "$.data.optionGroups[0].menuOptionGroupId");

        String group = "{\"menuOptionGroupId\":%d,\"optionGroupName\":\"%s\",\"required\":false,"
                + "\"maxSelectCount\":1,\"options\":[{\"menuOptionId\":%s,\"optionName\":\"x\",\"extraAmount\":0}]}";
        for (String groups : List.of(
                "[" + group.formatted(theirGroup, "남의 그룹", "null") + "]",
                // 선택지를 다른 그룹으로 옮기기
                "[" + group.formatted(topping, "토핑", mild) + "]",
                // 같은 그룹 ID 두 번
                "[" + group.formatted(taste, "하나", "null") + "," + group.formatted(taste, "둘", "null") + "]")) {
            save(access, menuId, groups).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("MENU_LIST_CHANGED"));
        }
        soldOut(other, mild, true).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("MENU_NOT_FOUND"));
        list(access).andExpect(jsonPath("$.data[0].optionGroups[0].options[0].soldOut").value(false));

        send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/owner/menus/" + menuId),
                access, "").andExpect(status().isOk());
        soldOut(access, mild, true).andExpect(status().isNotFound());
    }

    @Test
    void list_queryCountDoesNotGrowWithMenusAndGroups() throws Exception {
        Cookie access = owner();
        createMenu(access, GROUPS);
        long before = countQueries(access);

        createMenu(access, GROUPS);
        createMenu(access, GROUPS);

        assertThat(countQueries(access)).isEqualTo(before);
        list(access).andExpect(jsonPath("$.data[2].optionGroups.length()").value(2));
    }

    private long countQueries(Cookie access) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            statistics.clear();
            list(access);
            return statistics.getPrepareStatementCount();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    private String testOrder(Cookie access) throws Exception {
        return body(send(post("/api/owner/orders/test"), access, "").andExpect(status().isOk()));
    }

    @Test
    void testOrder_copiesRequiredOption_andKeepsItAfterMenuChanges() throws Exception {
        Cookie access = owner();
        String created = createMenu(access, GROUPS);
        long menuId = id(created, "$.data.menuId");
        // 첫 선택지가 품절이면 다음 선택지를 고른다
        soldOut(access, id(created, "$.data.optionGroups[0].options[0].menuOptionId"), true)
                .andExpect(status().isOk());

        String order = testOrder(access);
        long orderId = id(order, "$.data.orderId");
        assertThat(id(order, "$.data.totalAmount")).isEqualTo(21500);
        save(access, menuId, "[]").andExpect(status().isOk());

        mockMvc.perform(get("/api/owner/orders/" + orderId).cookie(access))
                .andExpect(jsonPath("$.data.items[0].lineAmount").value(18500))
                .andExpect(jsonPath("$.data.items[0].options.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].options[0].optionGroupName").value("맛"))
                .andExpect(jsonPath("$.data.items[0].options[0].optionName").value("매운맛"))
                .andExpect(jsonPath("$.data.items[0].options[0].extraAmount").value(500));

        String adminEmail = "option-admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(adminEmail, "AdminPass1!");
        Long adminId = userService.findCredentialByEmail(adminEmail).orElseThrow().userId();
        createdUserIds.add(adminId);
        Cookie admin = new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(adminId, UserRole.ADMIN, false));
        mockMvc.perform(get("/api/admin/orders/" + orderId).cookie(admin))
                .andExpect(jsonPath("$.data.items[0].options[0].optionName").value("매운맛"));
    }

    @Test
    void testOrder_allRequiredOptionsSoldOut_createdWithoutOption() throws Exception {
        Cookie access = owner();
        String created = createMenu(access, GROUPS);
        for (int i = 0; i < 2; i++) {
            soldOut(access, id(created, "$.data.optionGroups[0].options[" + i + "].menuOptionId"), true)
                    .andExpect(status().isOk());
        }

        String order = testOrder(access);

        assertThat(id(order, "$.data.totalAmount")).isEqualTo(21000);
        assertThat(JsonPath.<List<Object>>read(order, "$.data.items[0].options")).isEmpty();
    }

    @Test
    void save_concurrentTwice_keepsOneSetOfGroups() throws Exception {
        Cookie access = owner();
        long menuId = id(createMenu(access, "[]"), "$.data.menuId");
        for (int i = 0; i < 5; i++) {
            save(access, menuId, "[]").andExpect(status().isOk());
            CountDownLatch start = new CountDownLatch(1);
            List<CompletableFuture<Integer>> saves = new ArrayList<>();
            for (int thread = 0; thread < 2; thread++) {
                saves.add(CompletableFuture.supplyAsync(() -> {
                    try {
                        start.await();
                        return save(access, menuId, GROUPS).andReturn().getResponse().getStatus();
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }));
            }
            start.countDown();
            for (CompletableFuture<Integer> saved : saves) {
                assertThat(saved.get(10, TimeUnit.SECONDS)).isEqualTo(200);
            }
            list(access).andExpect(jsonPath("$.data[0].optionGroups.length()").value(2));
        }
    }
}
