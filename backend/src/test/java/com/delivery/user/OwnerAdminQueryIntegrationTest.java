package com.delivery.user;

import com.delivery.support.AdminContext;
import org.junit.jupiter.api.BeforeEach;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영자 사장님 목록·상세 조회 API(§2)를 실제 DB·보안 설정으로 확인한다. 가게 생성(StoreCreateExecutor)이
 * 별도 트랜잭션(REQUIRES_NEW)이라 {@code @Transactional} 롤백을 쓰지 않고 직접 정리한다 (backend.md).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class OwnerAdminQueryIntegrationTest {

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

    private final List<Long> createdUserIds = new ArrayList<>();

    /** 서비스로 직접 사장님을 등록할 때 작업 기록이 읽을 운영자를 둔다. */
    @BeforeEach
    void loginAdmin() {
        adminCookie();
        AdminContext.login(createdUserIds.get(0));
    }

    @AfterEach
    void cleanUp() {
        AdminContext.clear();
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN "
                    + "(SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private static String tag() {
        return "오너태그" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String emailFor(String localPart) {
        return localPart + "-" + UUID.randomUUID() + "@test.com";
    }

    /** 비밀번호가 있는(ACTIVE 후보) 사장님을 만든다. */
    private Long createActiveOwner(String name, String email) {
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, "OwnerPass1!", name);
        createdUserIds.add(response.userId());
        return response.userId();
    }

    /** 비밀번호 없이(PENDING) 사장님을 만든다. */
    private Long createPendingOwner(String name, String email) {
        OwnerRegisterResponseVo response = userService.registerOwner(new OwnerRegisterRequestVo(email, name));
        createdUserIds.add(response.userId());
        return response.userId();
    }

    private void suspend(Long userId) {
        jdbcTemplate.update("UPDATE tb_user SET user_status = 'SUSPENDED' WHERE user_id = ?", userId);
    }

    /** 운영자 계정을 만들고 바로 쓸 수 있는 ACCESS_TOKEN 쿠키를 만든다(로그인 API를 거치지 않는다). */
    private Cookie adminCookie() {
        String email = emailFor("admin");
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long adminId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(adminId);
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(adminId, UserRole.ADMIN, false));
    }

    private Cookie roleCookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    @Test
    void listOwners_filtersByStatus_andCountsIgnoreStatusButHonorSearch() throws Exception {
        String tag = tag();
        Long active = createActiveOwner(tag + "-사용중", emailFor("active"));
        Long pending = createPendingOwner(tag + "-대기", emailFor("pending"));
        Long suspended = createActiveOwner(tag + "-정지", emailFor("suspended"));
        suspend(suspended);
        Cookie admin = adminCookie();

        mockMvc.perform(get("/api/admin/owners").param("q", tag).param("status", "ACTIVE").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].userId").value(active))
                .andExpect(jsonPath("$.data.items[0].ownerStatus").value("ACTIVE"));

        mockMvc.perform(get("/api/admin/owners").param("q", tag).param("status", "PENDING").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].userId").value(pending))
                .andExpect(jsonPath("$.data.items[0].ownerStatus").value("PENDING"));

        mockMvc.perform(get("/api/admin/owners").param("q", tag).param("status", "SUSPENDED").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].userId").value(suspended))
                .andExpect(jsonPath("$.data.items[0].ownerStatus").value("SUSPENDED"));

        // 상태 필터 없이 q만 주면 3명 다 나오고, counts는 상태 필터를 무시하고 q만 반영한다 (D6)
        mockMvc.perform(get("/api/admin/owners").param("q", tag).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(3))
                .andExpect(jsonPath("$.data.counts.all").value(3))
                .andExpect(jsonPath("$.data.counts.active").value(1))
                .andExpect(jsonPath("$.data.counts.pending").value(1))
                .andExpect(jsonPath("$.data.counts.suspended").value(1));
    }

    @Test
    void listOwners_emailSearch_exactMatchOnly() throws Exception {
        String email = emailFor("exact");
        createActiveOwner(tag() + "-이메일검색", email);
        Cookie admin = adminCookie();

        mockMvc.perform(get("/api/admin/owners").param("q", email).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].maskedEmail")
                        .value(email.charAt(0) + "****" + email.substring(email.indexOf('@'))));

        // 로컬 파트만 일부 같은 다른 이메일로는 매칭되지 않는다(부분 일치 아님, D2)
        mockMvc.perform(get("/api/admin/owners")
                        .param("q", email.substring(0, email.indexOf('@') - 1) + "x@test.com").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    void listOwners_nameSearch_partialMatch() throws Exception {
        String tag = tag();
        createActiveOwner(tag + "검색대상", emailFor("partial"));
        Cookie admin = adminCookie();

        mockMvc.perform(get("/api/admin/owners").param("q", tag).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1));
    }

    @Test
    void listOwners_pagination_splitsAcrossPages() throws Exception {
        String tag = tag();
        for (int i = 0; i < 21; i++) {
            createActiveOwner(tag + "-" + i, emailFor("page" + i));
        }
        Cookie admin = adminCookie();

        MvcResult firstPage = mockMvc.perform(get("/api/admin/owners").param("q", tag).param("page", "0").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(20))
                .andExpect(jsonPath("$.data.totalCount").value(21))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andReturn();
        assertThat((Integer) JsonPath.read(firstPage.getResponse().getContentAsString(), "$.data.page")).isZero();

        mockMvc.perform(get("/api/admin/owners").param("q", tag).param("page", "1").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1));
    }

    @Test
    void getOwnerDetail_notOwner_returnsNotFound() throws Exception {
        Long customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-" + UUID.randomUUID(), "손님");
        createdUserIds.add(customerId);
        Cookie admin = adminCookie();

        mockMvc.perform(get("/api/admin/owners/" + customerId).cookie(admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(get("/api/admin/owners/999999999").cookie(admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void getOwnerDetail_withStore_includesStoreSummary() throws Exception {
        String email = emailFor("withstore");
        Long ownerId = createActiveOwner(tag() + "-가게있음", email);
        storeService.saveMyStore(ownerId, new StoreSaveRequestVo("바삭치킨", Set.of("CHICKEN"), 10_000L, 3_000L));
        Cookie admin = adminCookie();

        mockMvc.perform(get("/api/admin/owners/" + ownerId).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userEmail").value(email))
                .andExpect(jsonPath("$.data.store.storeName").value("바삭치킨"))
                .andExpect(jsonPath("$.data.store.categoryCodes[0]").value("CHICKEN"))
                .andExpect(jsonPath("$.data.store.minOrderAmount").value(10000))
                .andExpect(jsonPath("$.data.store.deliveryFee").value(3000));
    }

    @Test
    void getOwnerDetail_withoutStore_storeIsNull() throws Exception {
        Long ownerId = createActiveOwner(tag() + "-가게없음", emailFor("nostore"));
        Cookie admin = adminCookie();

        mockMvc.perform(get("/api/admin/owners/" + ownerId).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.store").doesNotExist());
    }

    @Test
    void getOwnerDetail_recentLogins_limitedTo10AndIpMasked() throws Exception {
        Long ownerId = createActiveOwner(tag() + "-로그인기록", emailFor("logins"));
        OffsetDateTime base = OffsetDateTime.now();
        for (int i = 0; i < 12; i++) {
            jdbcTemplate.update(
                    "INSERT INTO tb_user_login_history (user_id, login_type, success_yn, client_ip, created_at) "
                            + "VALUES (?, 'EMAIL', 'Y', ?, ?)",
                    ownerId, "211.36.12." + i, base.plusMinutes(i));
        }
        Cookie admin = adminCookie();

        MvcResult result = mockMvc.perform(get("/api/admin/owners/" + ownerId).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recentLogins.length()").value(10))
                .andExpect(jsonPath("$.data.recentLogins[0].maskedIp").value("211.36.**.**"))
                .andReturn();
        // 최신순 — 가장 나중에 만든(i=11) 기록이 맨 앞이어야 한다
        String firstLoginAt = JsonPath.read(result.getResponse().getContentAsString(), "$.data.recentLogins[0].loginAt");
        assertThat(firstLoginAt).contains(String.valueOf(base.plusMinutes(11).getMinute()));
    }

    @Test
    void adminOwnersEndpoints_forbiddenForOwnerAndCustomerTokens() throws Exception {
        Long ownerId = createActiveOwner(tag() + "-권한", emailFor("role"));
        Long customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-" + UUID.randomUUID(), "손님");
        createdUserIds.add(customerId);

        mockMvc.perform(get("/api/admin/owners").cookie(roleCookie(ownerId, UserRole.OWNER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/owners").cookie(roleCookie(customerId, UserRole.CUSTOMER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/owners/" + ownerId).cookie(roleCookie(ownerId, UserRole.OWNER)))
                .andExpect(status().isForbidden());
    }
}
