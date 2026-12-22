package com.delivery.auth;

import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import com.delivery.support.TestTags;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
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
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 로그인 → 내 정보 → 재발급(로테이션·재사용 감지) → 로그아웃, CSRF, 역할별 권한을 실제 DB로 확인한다.
 * 로그인마다 tb_user_login_history가 REQUIRES_NEW로 즉시 커밋되고 그 user_id가 실제로 존재해야 하므로
 * {@code @Transactional}을 붙이지 않는다 — 대신 테스트가 만든 회원·이력·토큰을 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 이 클래스는 메일 발송이 목적이 아니라, 관리자 등록 테스트가 실제 SMTP를 타지 않게만 막는다 (Task3). */
    @MockitoBean
    private JavaMailSender mailSender;

    private String ownerEmail;
    /** 테스트가 만든 회원 ID. @AfterEach에서 이력·토큰·회원 행을 지우는 데 쓴다. */
    private final List<Long> createdUserIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        when(mailSender.createMimeMessage())
                .thenAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));
        ownerEmail = "owner-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo owner = userService.createOwnerWithPassword(ownerEmail, PASSWORD, "테스트 사장님");
        createdUserIds.add(owner.userId());
    }

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_mail_send_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_password_setup_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    /** 이메일로 등록된 회원의 user_id를 조회해 정리 대상에 더한다. */
    private void trackForCleanup(String email) {
        createdUserIds.add(jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email)));
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn();
    }

    private Cookie cookie(MvcResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertThat(cookie).as(name + " 쿠키").isNotNull();
        return cookie;
    }

    private MvcResult refresh(Cookie refreshCookie) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refreshCookie)).andReturn();
    }

    @Test
    void login_success_setsHttpOnlyCookies() throws Exception {
        MvcResult result = login(ownerEmail, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        Cookie access = cookie(result, "ACCESS_TOKEN");
        Cookie refresh = cookie(result, "REFRESH_TOKEN");
        assertThat(access.isHttpOnly()).isTrue();
        assertThat(access.getPath()).isEqualTo("/");
        assertThat(refresh.isHttpOnly()).isTrue();
        assertThat(refresh.getPath()).isEqualTo("/api/auth");
        assertThat(result.getResponse().getContentAsString()).contains("\"userRole\":\"OWNER\"");
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        MvcResult result = login(ownerEmail, "wrong-password");

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(result.getResponse().getContentAsString()).contains("LOGIN_FAILED");
    }

    @Test
    void login_unknownEmail_returns401() throws Exception {
        String unknownEmail = "unknown-" + UUID.randomUUID() + "@test.com";

        MvcResult result = login(unknownEmail, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(result.getResponse().getContentAsString()).contains("LOGIN_FAILED");
    }

    @Test
    void login_withoutCsrf_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ownerEmail, PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("CSRF_INVALID"));
    }

    @Test
    // csrfEndpoint_setsXsrfCookie와 같은 이유로 새 스프링 컨텍스트가 필요하다
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    void login_withXsrfCookieAndHeader_succeeds() throws Exception {
        Cookie xsrf = cookie(mockMvc.perform(get("/api/auth/csrf")).andReturn(), "XSRF-TOKEN");

        mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ownerEmail, PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void me_withAccessCookie_returnsMember_withoutToken_returns401() throws Exception {
        Cookie access = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        mockMvc.perform(get("/api/auth/me").cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userName").value("테스트 사장님"))
                .andExpect(jsonPath("$.data.userRole").value("OWNER"));
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void me_withBearerHeader_returnsMember() throws Exception {
        Cookie access = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + access.getValue()))
                .andExpect(status().isOk());
    }

    @Test
    void refresh_rotates_andImmediateReuseRejectedWithoutRevokingNewToken() throws Exception {
        Cookie first = cookie(login(ownerEmail, PASSWORD), "REFRESH_TOKEN");

        MvcResult rotated = refresh(first);
        assertThat(rotated.getResponse().getStatus()).isEqualTo(200);
        Cookie second = cookie(rotated, "REFRESH_TOKEN");
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        // 교체된 직후(유예 시간 안)의 재사용 → 그 요청 자체는 거부하되, 다른 탭의 정상 재발급일 수 있어
        // 방금 발급한 새 토큰(second)까지 폐기하지는 않는다. 유예 시간이 지난 재사용의 전체 폐기는
        // RefreshTokenConcurrencyIntegrationTest에서 커밋까지 확인한다.
        MvcResult reused = refresh(first);
        assertThat(reused.getResponse().getStatus()).isEqualTo(401);
        assertThat(reused.getResponse().getContentAsString()).contains("INVALID_REFRESH_TOKEN");
        assertThat(refresh(second).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void logout_revokesRefreshToken_andClearsCookies() throws Exception {
        Cookie refreshCookie = cookie(login(ownerEmail, PASSWORD), "REFRESH_TOKEN");

        MvcResult result = mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(refreshCookie)).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookie(result, "ACCESS_TOKEN").getMaxAge()).isZero();
        assertThat(cookie(result, "REFRESH_TOKEN").getMaxAge()).isZero();
        assertThat(refresh(refreshCookie).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void logout_withoutToken_returns200() throws Exception {
        mockMvc.perform(post("/api/auth/logout").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void adminRegistersOwner_ownerForbidden_duplicateConflict() throws Exception {
        String adminEmail = "admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(adminEmail, PASSWORD);
        trackForCleanup(adminEmail);
        // createAdminIfAbsent는 S3에 따라 항상 최초 변경 필수로 만든다 — 이 테스트는 그게 목적이 아니라서 꺼 둔다
        jdbcTemplate.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_email_hash = ?",
                userService.hashEmail(adminEmail));
        Cookie adminAccess = cookie(login(adminEmail, PASSWORD), "ACCESS_TOKEN");
        Cookie ownerAccess = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");
        String newOwnerEmail = "new-" + UUID.randomUUID() + "@test.com";
        String newOwner = "{\"email\":\"%s\",\"userName\":\"새 사장님\"}".formatted(newOwnerEmail);

        mockMvc.perform(post("/api/admin/owners").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userName").value("새 사장님"));
        trackForCleanup(newOwnerEmail);
        mockMvc.perform(post("/api/admin/owners").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_EMAIL"));
        mockMvc.perform(post("/api/admin/owners").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(ownerAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void adminApi_anonymous_returns401() throws Exception {
        String newOwner = "{\"email\":\"new-%s@test.com\",\"userName\":\"새 사장님\"}".formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/admin/owners").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    // CSRF 쿠키 발급을 검증하려면 진짜로 새 토큰이 내려가야 한다. .with(csrf())를 쓰는 다른 테스트가 먼저
    // 실행되면 MockMvc 보안 테스트 지원이 CsrfFilter의 상태에 영향을 줘 쿠키가 안 내려가는 환경 문제가 있어
    // 이 테스트만 매번 새 스프링 컨텍스트로 띄운다
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    void csrfEndpoint_setsXsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf")).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookie(result, "XSRF-TOKEN").isHttpOnly()).isFalse();
    }
}
