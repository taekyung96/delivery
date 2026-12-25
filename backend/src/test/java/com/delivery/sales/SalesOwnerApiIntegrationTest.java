package com.delivery.sales;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.order.service.OrderService;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.ExcelReader;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사장님 매출·정산 API를 실제 DB로 확인한다. 지금 시각은 2026-12-22(화) 14:00(서울)로 고정한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class SalesOwnerApiIntegrationTest {

    private static final String TODAY = "/api/owner/sales?from=2026-12-22&to=2026-12-22";

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(OffsetDateTime.parse("2026-12-22T14:00:00+09:00").toInstant(), ZoneOffset.UTC);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private StoreService storeService;

    @Autowired
    private MenuService menuService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            String myStores = "SELECT store_id FROM tb_store WHERE owner_user_id = ?";
            jdbcTemplate.update("DELETE FROM tb_order_item WHERE order_id IN "
                    + "(SELECT order_id FROM tb_order WHERE store_id IN (" + myStores + "))", userId);
            jdbcTemplate.update("DELETE FROM tb_order WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_owner_download_log WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private Long createOwner() {
        String email = "sales-owner-" + UUID.randomUUID() + "@test.com";
        Long userId = userService.createOwnerWithPassword(email, "OwnerPass1!", "사장님").userId();
        createdUserIds.add(userId);
        return userId;
    }

    /** 배달팁 3,000원, 메뉴 "후라이드" 15,000원인 가게의 사장님. */
    private Long createOwnerWithStore() {
        Long ownerId = createOwner();
        storeService.saveMyStore(ownerId, new StoreSaveRequestVo("가게", Set.of("CHICKEN"), 0L, 3000L));
        menuService.createMenu(ownerId, new MenuSaveRequestVo("후라이드", null, 15000L, null, null));
        return ownerId;
    }

    /** 총액 18,000원 주문을 만들어 지정한 시각에 조리 완료한 실제 주문으로 바꾼다. */
    private long completed(Long ownerId, String completedAt) {
        long orderId = orderService.createTestOrder(ownerId).summary().orderId();
        jdbcTemplate.update("UPDATE tb_order SET order_status = 'COMPLETED', test_order_yn = 'N', "
                + "completed_at = ?::timestamptz WHERE order_id = ?", completedAt, orderId);
        return orderId;
    }

    private void canceled(Long ownerId, String canceledBy, String canceledAt) {
        long orderId = orderService.createTestOrder(ownerId).summary().orderId();
        jdbcTemplate.update("UPDATE tb_order SET order_status = 'CANCELED', test_order_yn = 'N', canceled_by = ?, "
                + "canceled_at = ?::timestamptz WHERE order_id = ?", canceledBy, canceledAt, orderId);
    }

    private ResultActions request(Long userId, UserRole role, String path) throws Exception {
        return mockMvc.perform(get(path)
                .cookie(new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false))));
    }

    private ResultActions request(Long ownerId, String path) throws Exception {
        return request(ownerId, UserRole.OWNER, path);
    }

    @Test
    void report_countsOnlyCompletedRealOrdersOfMyStore_bySeoulDate() throws Exception {
        Long ownerId = createOwnerWithStore();
        completed(ownerId, "2026-12-22T00:00:00+09:00");
        completed(ownerId, "2026-12-21T23:59:59+09:00");
        // 빠져야 하는 주문: 테스트, 조리 중, 거절, 손님 취소, 다른 가게
        jdbcTemplate.update("UPDATE tb_order SET order_status = 'COMPLETED', completed_at = "
                + "'2026-12-22T10:00:00+09:00' WHERE order_id = ?", orderService.createTestOrder(ownerId).summary().orderId());
        orderService.accept(ownerId, orderService.createTestOrder(ownerId).summary().orderId(), 30);
        canceled(ownerId, "OWNER", "2026-12-22T11:00:00+09:00");
        canceled(ownerId, "CUSTOMER", "2026-12-22T11:00:00+09:00");
        completed(createOwnerWithStore(), "2026-12-22T10:00:00+09:00");

        request(ownerId, "/api/owner/sales?from=2026-12-21&to=2026-12-23")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.amount").value(36000))
                .andExpect(jsonPath("$.data.summary.count").value(2))
                .andExpect(jsonPath("$.data.summary.average").value(18000))
                .andExpect(jsonPath("$.data.summary.rejectedCount").value(1))
                .andExpect(jsonPath("$.data.days.length()").value(3))
                .andExpect(jsonPath("$.data.days[0].amount").value(18000))
                .andExpect(jsonPath("$.data.days[1].amount").value(18000))
                .andExpect(jsonPath("$.data.days[1].rejectedCount").value(1))
                .andExpect(jsonPath("$.data.days[2].amount").value(0))
                .andExpect(jsonPath("$.data.days[2].settlementDay").value(true))
                .andExpect(jsonPath("$.data.hours.length()").value(0));

        request(ownerId, TODAY)
                .andExpect(jsonPath("$.data.summary.amount").value(18000))
                .andExpect(jsonPath("$.data.hours.length()").value(24))
                .andExpect(jsonPath("$.data.hours[0].amount").value(18000));
    }

    @Test
    void comparison_withToday_countsPreviousPeriodOnlyUntilSameTime() throws Exception {
        Long ownerId = createOwnerWithStore();
        completed(ownerId, "2026-12-22T09:00:00+09:00");
        // 지난주 화요일 14시 전과 후
        completed(ownerId, "2026-12-15T13:59:00+09:00");
        completed(ownerId, "2026-12-15T14:01:00+09:00");
        // 지난달 1일 ~ 22일 14시 전과 후
        completed(ownerId, "2026-11-22T13:00:00+09:00");
        completed(ownerId, "2026-11-22T15:00:00+09:00");
        // 어제와 그 전날: 오늘이 없는 기간은 앞 날 전체를 센다
        completed(ownerId, "2026-12-21T20:00:00+09:00");
        completed(ownerId, "2026-12-20T20:00:00+09:00");

        // 이번 달(15·15·20·21·22일) 90,000 vs 지난달 같은 시각까지 18,000
        request(ownerId, "/api/owner/sales/home")
                .andExpect(jsonPath("$.data.today").value("2026-12-22"))
                .andExpect(jsonPath("$.data.todaySales.amount").value(18000))
                .andExpect(jsonPath("$.data.todaySales.changeRate").value(0))
                .andExpect(jsonPath("$.data.month.amount").value(90000))
                .andExpect(jsonPath("$.data.month.changeRate").value(400))
                .andExpect(jsonPath("$.data.nextSettlement.payDate").value("2026-12-23"));

        // 12-16~22의 앞 기간은 12-09~15 14시까지
        request(ownerId, "/api/owner/sales?from=2026-12-16&to=2026-12-22")
                .andExpect(jsonPath("$.data.previous.amount").value(18000));
        request(ownerId, "/api/owner/sales?from=2026-12-21&to=2026-12-21")
                .andExpect(jsonPath("$.data.previous.amount").value(18000))
                .andExpect(jsonPath("$.data.change.amount").value(0));
    }

    @Test
    void menus_mergeRenamedMenuByMenuId() throws Exception {
        Long ownerId = createOwnerWithStore();
        completed(ownerId, "2026-12-22T09:00:00+09:00");
        long latest = completed(ownerId, "2026-12-22T10:00:00+09:00");
        jdbcTemplate.update("UPDATE tb_order_item SET menu_name = '바삭 후라이드' WHERE order_id = ?", latest);

        request(ownerId, TODAY)
                .andExpect(jsonPath("$.data.menus.length()").value(1))
                .andExpect(jsonPath("$.data.menus[0].menuName").value("바삭 후라이드"))
                .andExpect(jsonPath("$.data.menus[0].quantity").value(2))
                .andExpect(jsonPath("$.data.menus[0].amount").value(30000))
                .andExpect(jsonPath("$.data.menus[0].ratio").value(100));
    }

    @Test
    void settlements_startFromFirstSaleWeek() throws Exception {
        Long ownerId = createOwnerWithStore();
        completed(ownerId, "2026-12-09T12:00:00+09:00");
        completed(ownerId, "2026-12-20T23:59:59+09:00");

        request(ownerId, "/api/owner/settlements")
                .andExpect(jsonPath("$.data.settlements.length()").value(3))
                .andExpect(jsonPath("$.data.settlements[0].status").value("CALCULATING"))
                .andExpect(jsonPath("$.data.settlements[0].salesAmount").value(0))
                .andExpect(jsonPath("$.data.settlements[1].status").value("SCHEDULED"))
                .andExpect(jsonPath("$.data.settlements[2].statusLabel").value("정산 완료"))
                .andExpect(jsonPath("$.data.next.from").value("2026-12-14"))
                .andExpect(jsonPath("$.data.next.orderCount").value(1))
                .andExpect(jsonPath("$.data.next.settlementAmount").value(16560))
                .andExpect(jsonPath("$.data.rules.brokerageFeePercent").value(5));
    }

    @Test
    void withoutPeriod_returnsLastSevenDays() throws Exception {
        request(createOwner(), "/api/owner/sales")
                .andExpect(jsonPath("$.data.today").value("2026-12-22"))
                .andExpect(jsonPath("$.data.from").value("2026-12-16"))
                .andExpect(jsonPath("$.data.to").value("2026-12-22"));
    }

    @Test
    void invalidPeriod_isBadRequest() throws Exception {
        Long ownerId = createOwner();
        for (String query : List.of("from=2026-12-02&to=2026-12-01", "from=2026-11-01&to=2026-12-02",
                "from=2026-13-01&to=2026-12-02", "from=abc&to=2026-12-02", "from=2026-12-01")) {
            request(ownerId, "/api/owner/sales?" + query)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
        }
        request(ownerId, "/api/owner/sales?from=2026-12-01&to=2026-12-31").andExpect(status().isOk());
    }

    @Test
    void customer_isForbidden_andOwnerWithoutStoreGetsZero() throws Exception {
        Long ownerId = createOwner();
        for (String path : List.of("/api/owner/sales/home", TODAY, "/api/owner/settlements")) {
            request(ownerId, UserRole.CUSTOMER, path).andExpect(status().isForbidden());
        }
        request(ownerId, "/api/owner/sales/home")
                .andExpect(jsonPath("$.data.todaySales.amount").value(0))
                .andExpect(jsonPath("$.data.todaySales.average").isEmpty())
                .andExpect(jsonPath("$.data.todaySales.changeRate").isEmpty());
        request(ownerId, TODAY).andExpect(jsonPath("$.data.summary.count").value(0));
        request(ownerId, "/api/owner/settlements")
                .andExpect(jsonPath("$.data.settlements.length()").value(0))
                .andExpect(jsonPath("$.data.next.settlementAmount").value(0));
    }

    @Test
    void files_matchTheScreen_andRecordEachDownload() throws Exception {
        Long ownerId = createOwnerWithStore();
        completed(ownerId, "2026-12-15T10:00:00+09:00");
        completed(ownerId, "2026-12-22T10:00:00+09:00");

        List<List<String>> sales = download(ownerId, "/api/owner/sales/file?from=2026-12-21&to=2026-12-22");
        assertThat(sales).containsExactly(
                List.of("날짜", "주문", "매출", "주문당 평균", "거절"),
                List.of("2026-12-21", "0", "0", "", "0"),
                List.of("2026-12-22", "1", "18,000", "18,000", "0"));
        List<List<String>> hours = download(ownerId, "/api/owner/sales/file?from=2026-12-22&to=2026-12-22");
        assertThat(hours).hasSize(25).contains(List.of("시간", "주문", "매출"), List.of("10시", "1", "18,000"));
        List<List<String>> settlements = download(ownerId, "/api/owner/settlements/file");
        assertThat(settlements).containsExactly(
                List.of("매출 시작일", "매출 종료일", "주문", "매출", "중개 수수료", "결제 수수료", "정산 금액", "정산일",
                        "상태"),
                List.of("2026-12-21", "2026-12-27", "1", "18,000", "-900", "-540", "16,560", "2026-12-30", "계산 중"),
                List.of("2026-12-14", "2026-12-20", "1", "18,000", "-900", "-540", "16,560", "2026-12-23", "예정"));

        assertThat(jdbcTemplate.queryForList("""
                SELECT download_type || '/' || download_condition || '/' || row_count FROM tb_owner_download_log
                WHERE owner_user_id = ? ORDER BY owner_download_log_id
                """, String.class, ownerId)).containsExactly(
                "SALES/기간 2026-12-21 ~ 2026-12-22/2",
                "SALES/기간 2026-12-22 ~ 2026-12-22/24",
                "SETTLEMENT/최근 12주/2");
    }

    private List<List<String>> download(Long ownerId, String path) throws Exception {
        return ExcelReader.read(request(ownerId, path).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
    }
}
