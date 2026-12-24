package com.delivery.auth;

import com.delivery.global.util.TotpUtils;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.support.MutableClock;
import com.delivery.support.TestTags;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 운영자 자동 로그아웃(I1·I2·I3·I7)과 비밀번호 90일 적용 시점(P1~P3·P5)을 실제 DB와 옮길 수 있는 시계로 확인한다.
 * 설정 값은 조회만 대역으로 바꾼다. 토큰 원문은 검증 메시지에 남지 않도록 상태 코드와 오류 코드만 비교한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
@DirtiesContext
class SessionIdleIntegrationTest {

    private static final String PASSWORD = "AdminPass1!";
    private static final String NEW_PASSWORD = "ChangedOk1!Bb";
    private static final SystemSettingKey IDLE = SystemSettingKey.valueOf("ADMIN_IDLE_MINUTES");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoSpyBean
    private SystemSettingService systemSettingService;
    @MockitoBean
    private JavaMailSender mailSender;
    @TestBean
    private Clock clock;

    private final List<Long> userIds = new ArrayList<>();

    static Clock clock() {
        return new MutableClock();
    }

    /** 로그인한 쿠키 한 벌. */
    private record Signed(Long userId, String email, Cookie access, Cookie refresh, String reason) {
    }

    @BeforeEach
    void setUp() {
        when(mailSender.createMimeMessage())
                .thenAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));
        ((MutableClock) clock).reset();
        doReturn(false).when(systemSettingService).isOn(SystemSettingKey.ADMIN_OTP_ENABLED);
        doReturn(60).when(systemSettingService).getInt(IDLE);
    }

    @AfterEach
    void cleanUp() {
        for (Long userId : userIds) {
            for (String table : List.of("tb_user_otp_recovery_code", "tb_user_otp", "tb_user_login_history",
                    "tb_refresh_token", "tb_user_password_history", "tb_idempotency_key", "tb_mail_send_history",
                    "tb_password_setup_token")) {
                jdbc.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
            }
            jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private void pass(Duration duration) {
        ((MutableClock) clock).advance(duration);
    }

    private String newAdmin() {
        String email = "idle-" + UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, PASSWORD);
        userIds.add(userService.findCredentialByEmail(email).orElseThrow().userId());
        jdbc.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", last());
        return email;
    }

    private String newOwner() {
        String email = "idle-" + UUID.randomUUID() + "@owner.test";
        userIds.add(userService.createOwnerWithPassword(email, PASSWORD, "테스트 사장님").userId());
        return email;
    }

    private Long last() {
        return userIds.get(userIds.size() - 1);
    }

    /** 비밀번호를 91일 전에 바꾼 것으로 만든다. */
    private void expirePassword(Long userId) {
        jdbc.update("UPDATE tb_user SET password_changed_at = ? WHERE user_id = ?",
                java.sql.Timestamp.from(clock.instant().minus(Duration.ofDays(91))), userId);
    }

    private MvcResult send(MockHttpServletRequestBuilder request, String body, Cookie... cookies) throws Exception {
        if (cookies.length > 0) {
            request.cookie(cookies);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request.with(csrf())).andReturn();
    }

    private Signed signed(String email, MvcResult result) throws Exception {
        assertThat(status(result)).isEqualTo(200);
        Cookie access = result.getResponse().getCookie("ACCESS_TOKEN");
        Cookie refresh = result.getResponse().getCookie("REFRESH_TOKEN");
        String path = result.getRequest().getRequestURI().equals("/api/auth/refresh")
                || result.getRequest().getRequestURI().equals("/api/auth/password") ? "$.data" : "$.data.user";
        return new Signed(userService.findCredentialByEmail(email).orElseThrow().userId(), email, access, refresh,
                read(result, path + ".passwordChangeReason"));
    }

    private Signed login(String email) throws Exception {
        return signed(email, send(post("/api/auth/login"),
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)));
    }

    private MvcResult refresh(Signed session) throws Exception {
        return send(post("/api/auth/refresh"), null, session.refresh());
    }

    private Signed refreshed(Signed session) throws Exception {
        return signed(session.email(), refresh(session));
    }

    private MvcResult activity(Signed session) throws Exception {
        return send(post("/api/auth/activity"), null, session.access(), session.refresh());
    }

    /** 활동 알림이 성공하면 Access 쿠키만 새로 바뀐다. */
    private Signed active(Signed session) throws Exception {
        MvcResult result = activity(session);
        assertThat(status(result)).isEqualTo(200);
        assertThat(result.getResponse().getCookie("REFRESH_TOKEN")).isNull();
        return new Signed(session.userId(), session.email(), result.getResponse().getCookie("ACCESS_TOKEN"),
                session.refresh(), session.reason());
    }

    private static int status(MvcResult result) {
        return result.getResponse().getStatus();
    }

    private static <T> T read(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private static String errorCode(MvcResult result) throws Exception {
        return status(result) < 400 ? "no-error" : read(result, "$.error.code");
    }

    /** 비밀번호 변경 필터에 걸리는지 — 매핑이 없는 경로라 통과하면 NOT_FOUND다. */
    private String protectedCall(Signed session) throws Exception {
        String path = jdbc.queryForObject("SELECT user_role FROM tb_user WHERE user_id = ?", String.class,
                session.userId()).equals("ADMIN") ? "/api/admin/anything" : "/api/owner/anything";
        return errorCode(send(get(path), null, session.access()));
    }

    @Test
    void refresh_justBeforeIdleLimit_succeeds_afterLimit_rejectsWithSessionIdle() throws Exception {
        Signed session = login(newAdmin());

        // 60분 + 여유 2분 직전
        pass(Duration.ofMinutes(62).minusSeconds(5));
        Signed next = refreshed(session);
        pass(Duration.ofSeconds(10));

        assertThat(errorCode(refresh(next))).isEqualTo("SESSION_IDLE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_refresh_token WHERE user_id = ? AND revoked_yn = 'N'",
                Long.class, session.userId())).isZero();
    }

    @Test
    void refreshAlone_doesNotExtendIdleLimit() throws Exception {
        Signed session = login(newAdmin());
        for (int i = 0; i < 6; i++) {
            pass(Duration.ofMinutes(10));
            session = refreshed(session);
        }
        pass(Duration.ofMinutes(3));

        assertThat(errorCode(refresh(session))).isEqualTo("SESSION_IDLE");
    }

    @Test
    void activity_extendsIdleLimit_andKeepsRefreshToken() throws Exception {
        Signed session = login(newAdmin());
        pass(Duration.ofMinutes(25));
        session = active(session);
        pass(Duration.ofMinutes(25));
        session = active(session);
        pass(Duration.ofMinutes(50));

        assertThat(status(refresh(session))).isEqualTo(200);
    }

    @Test
    void activity_afterIdleLimit_rejected() throws Exception {
        doReturn(10).when(systemSettingService).getInt(IDLE);
        Signed session = login(newAdmin());
        pass(Duration.ofMinutes(13));

        assertThat(status(activity(session))).isEqualTo(401);
        assertThat(errorCode(refresh(session))).isEqualTo("SESSION_IDLE");
    }

    @Test
    void adminAccessToken_isShortenedToIdleLimit_ownerKeepsThirtyMinutes() throws Exception {
        doReturn(10).when(systemSettingService).getInt(IDLE);
        Signed admin = login(newAdmin());
        Signed owner = login(newOwner());

        assertThat(admin.access().getMaxAge()).isBetween(715, 720);
        assertThat(owner.access().getMaxAge()).isEqualTo(1800);
        pass(Duration.ofMinutes(12).plusSeconds(1));
        assertThat(status(send(get("/api/auth/me"), null, admin.access()))).isEqualTo(401);
        assertThat(status(send(get("/api/auth/me"), null, owner.access()))).isEqualTo(200);
    }

    @Test
    void owner_isNotAffectedByIdleLimit_andCannotCallActivity() throws Exception {
        doReturn(10).when(systemSettingService).getInt(IDLE);
        Signed owner = login(newOwner());
        assertThat(errorCode(activity(owner))).isEqualTo("FORBIDDEN");

        pass(Duration.ofDays(13));

        assertThat(status(refresh(owner))).isEqualTo(200);
    }

    @Test
    void activity_rejectsRevokedToken_suspendedAccount_andChangedPassword() throws Exception {
        String email = newAdmin();
        Signed loggedOut = login(email);
        send(post("/api/auth/logout"), null, loggedOut.refresh());
        assertThat(status(activity(loggedOut))).isEqualTo(401);

        Signed suspended = login(email);
        jdbc.update("UPDATE tb_user SET user_status = 'SUSPENDED' WHERE user_id = ?", suspended.userId());
        assertThat(status(activity(suspended))).isEqualTo(401);

        jdbc.update("UPDATE tb_user SET user_status = 'ACTIVE' WHERE user_id = ?", suspended.userId());
        Signed changed = login(email);
        pass(Duration.ofSeconds(2));
        jdbc.update("UPDATE tb_user SET credentials_changed_at = ? WHERE user_id = ?",
                java.sql.Timestamp.from(clock.instant()), changed.userId());
        assertThat(status(activity(changed))).isEqualTo(401);
    }

    @Test
    void passwordExpiringWhileLoggedIn_doesNotBlock_evenAfterRefresh() throws Exception {
        Signed owner = login(newOwner());
        expirePassword(owner.userId());

        Signed next = refreshed(owner);

        assertThat(next.reason()).isNull();
        assertThat(protectedCall(next)).isEqualTo("NOT_FOUND");
        MvcResult me = send(get("/api/auth/me"), null, next.access());
        String reason = read(me, "$.data.passwordChangeReason");
        assertThat(reason).isNull();
        // 안내용 만료 일시 = 바꾼 일시 + 90일
        assertThat(Instant.parse(read(me, "$.data.passwordExpiresAt"))).isBefore(clock.instant());
    }

    @Test
    void loginAfterExpiry_isBlocked_andStaysBlockedAfterRefresh_untilChanged() throws Exception {
        String email = newOwner();
        expirePassword(last());
        Signed session = login(email);
        assertThat(session.reason()).isEqualTo("EXPIRED");

        Signed next = refreshed(refreshed(session));

        assertThat(next.reason()).isEqualTo("EXPIRED");
        assertThat(protectedCall(next)).isEqualTo("PASSWORD_CHANGE_REQUIRED");

        Signed changed = signed(email, send(post("/api/auth/password"),
                "{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(PASSWORD, NEW_PASSWORD),
                next.access()));
        assertThat(changed.reason()).isNull();
        assertThat(protectedCall(refreshed(changed))).isEqualTo("NOT_FOUND");
    }

    @Test
    void expiredAdmin_staysBlockedAfterActivity() throws Exception {
        String email = newAdmin();
        expirePassword(last());

        Signed session = active(login(email));

        assertThat(protectedCall(session)).isEqualTo("PASSWORD_CHANGE_REQUIRED");
        assertThat(protectedCall(refreshed(session))).isEqualTo("PASSWORD_CHANGE_REQUIRED");
    }

    @Test
    void initialPassword_staysBlockedAfterRefresh() throws Exception {
        String email = newOwner();
        jdbc.update("UPDATE tb_user SET password_change_required_yn = 'Y' WHERE user_id = ?", last());

        Signed next = refreshed(login(email));

        assertThat(next.reason()).isEqualTo("INITIAL");
        assertThat(protectedCall(next)).isEqualTo("PASSWORD_CHANGE_REQUIRED");
    }

    @Test
    void otpLogin_startsSessionWithSameRules() throws Exception {
        doReturn(true).when(systemSettingService).isOn(SystemSettingKey.ADMIN_OTP_ENABLED);
        doReturn(10).when(systemSettingService).getInt(IDLE);
        String email = newAdmin();
        expirePassword(last());

        Cookie pending = send(post("/api/auth/login"),
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .getResponse().getCookie("OTP_PENDING");
        // 임시 토큰은 활동 알림을 통과하지 못한다
        assertThat(status(send(post("/api/auth/activity"), null, new Cookie("ACCESS_TOKEN", pending.getValue()))))
                .isEqualTo(401);
        String secret = read(send(post("/api/auth/otp/setup"), null, pending), "$.data.secretKey");
        Signed session = signed(email, send(post("/api/auth/otp/setup/confirm"),
                "{\"code\":\"%s\"}".formatted(
                        TotpUtils.code(TotpUtils.base32Decode(secret), TotpUtils.step(clock.instant()))),
                pending));

        assertThat(session.reason()).isEqualTo("EXPIRED");
        assertThat(session.access().getMaxAge()).isBetween(715, 720);
        assertThat(refreshed(session).reason()).isEqualTo("EXPIRED");
    }

    @Test
    void idleSettingChange_appliesToNextRefresh_andIsAudited() throws Exception {
        doCallRealMethod().when(systemSettingService).getInt(IDLE);
        var original = jdbc.queryForMap(
                "SELECT setting_value, updated_by_user_id, updated_at FROM tb_system_setting WHERE setting_key = ?",
                IDLE.name());
        try {
            jdbc.update("UPDATE tb_system_setting SET setting_value = '60' WHERE setting_key = ?", IDLE.name());
            Signed admin = login(newAdmin());
            assertThat(status(send(put("/api/admin/settings/ADMIN_IDLE_MINUTES"), "{\"value\":\"9\"}",
                    admin.access()))).isEqualTo(400);
            assertThat(status(send(put("/api/admin/settings/ADMIN_IDLE_MINUTES"), "{\"value\":\"10\"}",
                    admin.access()))).isEqualTo(200);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_admin_audit_log "
                    + "WHERE admin_user_id = ? AND audit_action = 'SETTING_CHANGE'", Long.class, admin.userId()))
                    .isOne();

            pass(Duration.ofMinutes(13));

            assertThat(errorCode(refresh(admin))).isEqualTo("SESSION_IDLE");
        } finally {
            jdbc.update("UPDATE tb_system_setting SET setting_value = ?, updated_by_user_id = ?, updated_at = ? "
                    + "WHERE setting_key = ?", original.get("setting_value"), original.get("updated_by_user_id"),
                    original.get("updated_at"), IDLE.name());
        }
    }
}
