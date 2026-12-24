package com.delivery.auth;

import com.delivery.global.util.TotpUtils;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.support.MutableClock;
import com.delivery.support.TestTags;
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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 운영자 2차 인증 흐름(T1~T10)을 실제 DB로 확인한다. 2차 인증 설정은 DB 값을 바꾸지 않고 조회만 대역으로 바꿔,
 * 같은 DB를 쓰는 로컬 서버의 로그인에는 영향이 없다. 만든 회원과 그 데이터는 직접 지운다.
 * 코드·비밀키·토큰은 검증 메시지에 남지 않도록 상태 코드와 오류 코드만 비교한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
// 이 클래스만 쓰는 컨텍스트라, 끝나면 닫아 DB 커넥션을 돌려준다(캐시에 남으면 뒤 테스트의 연결이 모자란다)
@DirtiesContext
class AdminOtpIntegrationTest {

    private static final String PASSWORD = "AdminPass1!";
    private static final String NO_CODE = "no-code";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoSpyBean
    private SystemSettingService systemSettingService;
    @TestBean
    private Clock clock;

    private final List<Long> userIds = new ArrayList<>();

    static Clock clock() {
        return new MutableClock();
    }

    /** 연결을 마친 운영자. */
    private record Registered(String email, Long userId, String secret, List<String> recoveryCodes) {
    }

    @BeforeEach
    void setUp() {
        time().reset();
        otpEnabled(true);
    }

    @AfterEach
    void cleanUp() {
        for (Long userId : userIds) {
            for (String table : List.of("tb_user_otp_recovery_code", "tb_user_otp", "tb_user_login_history",
                    "tb_refresh_token", "tb_user_password_history", "tb_idempotency_key")) {
                // 마이그레이션 전에 실패해도 만든 회원은 지워지게 테이블이 있을 때만 지운다
                if (jdbc.queryForObject("SELECT to_regclass(?) IS NOT NULL", Boolean.class, table)) {
                    jdbc.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
                }
            }
            jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private MutableClock time() {
        return (MutableClock) clock;
    }

    private void otpEnabled(boolean enabled) {
        doReturn(enabled).when(systemSettingService).isOn(SystemSettingKey.ADMIN_OTP_ENABLED);
    }

    private String newAdmin() {
        String email = "otp-" + UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, PASSWORD);
        userIds.add(userService.findCredentialByEmail(email).orElseThrow().userId());
        // 초기 비밀번호 변경 안내가 다른 검증을 가리지 않게 한다
        jdbc.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", lastUserId());
        return email;
    }

    private Long lastUserId() {
        return userIds.get(userIds.size() - 1);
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

    private MvcResult login(String email, String password) throws Exception {
        return send(post("/api/auth/login"), "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    /** 비밀번호를 맞혀 임시 토큰 쿠키를 받는다. */
    private Cookie pending(String email) throws Exception {
        return login(email, PASSWORD).getResponse().getCookie("OTP_PENDING");
    }

    private MvcResult verify(Cookie pending, String code) throws Exception {
        return send(post("/api/auth/otp/verify"), "{\"code\":\"%s\"}".formatted(code), pending);
    }

    private MvcResult recover(Cookie pending, String recoveryCode) throws Exception {
        return send(post("/api/auth/otp/recovery"), "{\"recoveryCode\":\"%s\"}".formatted(recoveryCode), pending);
    }

    private static int status(MvcResult result) {
        return result.getResponse().getStatus();
    }

    private static <T> T read(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private static String errorCode(MvcResult result) throws Exception {
        return status(result) < 400 ? NO_CODE : read(result, "$.error.code");
    }

    private String code(String secret, long stepOffset) {
        return TotpUtils.code(TotpUtils.base32Decode(secret), TotpUtils.step(clock.instant()) + stepOffset);
    }

    private String wrongCode(String secret) {
        List<String> valid = List.of(code(secret, -1), code(secret, 0), code(secret, 1));
        for (int i = 0; ; i++) {
            String candidate = "%06d".formatted(i);
            if (!valid.contains(candidate)) {
                return candidate;
            }
        }
    }

    private Registered register() throws Exception {
        String email = newAdmin();
        Cookie pending = pending(email);
        String secret = read(send(post("/api/auth/otp/setup"), null, pending), "$.data.secretKey");
        MvcResult confirmed = send(post("/api/auth/otp/setup/confirm"),
                "{\"code\":\"%s\"}".formatted(code(secret, 0)), pending);
        assertThat(status(confirmed)).isEqualTo(200);
        // 연결에 쓴 30초 칸은 다시 못 쓰므로 다음 로그인을 위해 시간을 옮긴다
        time().advance(Duration.ofSeconds(90));
        return new Registered(email, lastUserId(), secret, read(confirmed, "$.data.recoveryCodes"));
    }

    private long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private long successCount(Long userId) {
        return count("SELECT count(*) FROM tb_user_login_history WHERE user_id = ? AND success_yn = 'Y'", userId);
    }

    private long refreshTokenCount(Long userId) {
        return count("SELECT count(*) FROM tb_refresh_token WHERE user_id = ? AND revoked_yn = 'N'", userId);
    }

    private long mismatchCount(Long userId) {
        return count("SELECT count(*) FROM tb_user_login_history WHERE user_id = ? "
                + "AND failure_reason IN ('OTP_MISMATCH', 'LOCK_STARTED', 'BAD_CREDENTIALS')", userId);
    }

    private static void assertNoLoginCookies(MvcResult result) {
        assertThat(result.getResponse().getCookie("ACCESS_TOKEN")).isNull();
        assertThat(result.getResponse().getCookie("REFRESH_TOKEN")).isNull();
    }

    @Test
    void disabled_loginIsUnchanged() throws Exception {
        otpEnabled(false);
        String email = newAdmin();

        MvcResult result = login(email, PASSWORD);

        assertThat(status(result)).isEqualTo(200);
        assertThat((Object) read(result, "$.data.otpStep")).isNull();
        assertThat((String) read(result, "$.data.user.userRole")).isEqualTo("ADMIN");
        assertThat(result.getResponse().getCookie("ACCESS_TOKEN")).isNotNull();
        assertThat(result.getResponse().getCookie("OTP_PENDING")).isNull();
        assertThat(successCount(lastUserId())).isEqualTo(1);
    }

    @Test
    void enabled_owner_isNotAffected() throws Exception {
        String email = "otp-" + UUID.randomUUID() + "@test.com";
        userIds.add(userService.createOwnerWithPassword(email, PASSWORD, "2차 인증 테스트 사장님").userId());

        MvcResult result = login(email, PASSWORD);

        assertThat((Object) read(result, "$.data.otpStep")).isNull();
        assertThat(result.getResponse().getCookie("ACCESS_TOKEN")).isNotNull();
    }

    @Test
    void enabled_passwordOnly_isNotALogin() throws Exception {
        String email = newAdmin();

        MvcResult result = login(email, PASSWORD);

        assertThat(status(result)).isEqualTo(200);
        assertThat((String) read(result, "$.data.otpStep")).isEqualTo("SETUP");
        assertThat((Object) read(result, "$.data.user")).isNull();
        assertNoLoginCookies(result);
        Cookie pending = result.getResponse().getCookie("OTP_PENDING");
        assertThat(pending.isHttpOnly()).isTrue();
        assertThat(pending.getPath()).isEqualTo("/api/auth");
        assertThat(result.getResponse().getHeader("Set-Cookie")).contains("SameSite=Lax");
        assertThat(successCount(lastUserId())).isZero();
        assertThat(refreshTokenCount(lastUserId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_user WHERE user_id = ? AND last_login_at IS NOT NULL",
                lastUserId())).isZero();
    }

    @Test
    void pendingToken_andAccessToken_areNotInterchangeable() throws Exception {
        Registered admin = register();
        Cookie pending = pending(admin.email());
        String token = pending.getValue();

        assertThat(status(send(get("/api/admin/settings"), null, new Cookie("ACCESS_TOKEN", token)))).isEqualTo(401);
        assertThat(status(send(get("/api/auth/me"), null, new Cookie("ACCESS_TOKEN", token)))).isEqualTo(401);
        assertThat(status(send(get("/api/admin/settings").header("Authorization", "Bearer " + token), null)))
                .isEqualTo(401);
        assertThat(status(send(get("/api/admin/settings"), null, pending))).isEqualTo(401);

        MvcResult loggedIn = verify(pending, code(admin.secret(), 0));
        String access = loggedIn.getResponse().getCookie("ACCESS_TOKEN").getValue();
        assertThat(errorCode(verify(new Cookie("OTP_PENDING", access), "000000"))).isEqualTo("OTP_SESSION_EXPIRED");
        assertThat(errorCode(send(post("/api/auth/otp/setup"), null, new Cookie("OTP_PENDING", access))))
                .isEqualTo("OTP_SESSION_EXPIRED");
    }

    @Test
    void correctCode_logsIn_andSameCodeIsRejected() throws Exception {
        Registered admin = register();
        long successBefore = successCount(admin.userId());
        MvcResult first = login(admin.email(), PASSWORD);
        assertThat((String) read(first, "$.data.otpStep")).isEqualTo("CODE");
        assertNoLoginCookies(first);
        String code = code(admin.secret(), 0);

        MvcResult result = verify(first.getResponse().getCookie("OTP_PENDING"), code);

        assertThat(status(result)).isEqualTo(200);
        assertThat((String) read(result, "$.data.user.userRole")).isEqualTo("ADMIN");
        assertThat(result.getResponse().getCookie("ACCESS_TOKEN")).isNotNull();
        assertThat(result.getResponse().getCookie("REFRESH_TOKEN")).isNotNull();
        assertThat(result.getResponse().getCookie("OTP_PENDING").getMaxAge()).isZero();
        assertThat(successCount(admin.userId())).isEqualTo(successBefore + 1);
        MvcResult reused = verify(pending(admin.email()), code);
        assertThat(errorCode(reused)).isEqualTo("OTP_MISMATCH");
        assertThat((Integer) read(reused, "$.error.details.failureCount")).isEqualTo(1);
    }

    @Test
    void oneStepEitherSide_isAllowed_twoStepsAreNot() throws Exception {
        Registered admin = register();
        assertThat(errorCode(verify(pending(admin.email()), code(admin.secret(), -2)))).isEqualTo("OTP_MISMATCH");
        assertThat(errorCode(verify(pending(admin.email()), code(admin.secret(), 2)))).isEqualTo("OTP_MISMATCH");
        assertThat(status(verify(pending(admin.email()), code(admin.secret(), -1)))).isEqualTo(200);
        assertThat(status(verify(pending(admin.email()), code(admin.secret(), 1)))).isEqualTo(200);
    }

    @Test
    void passwordAndCodeFailures_countTogether_andLock() throws Exception {
        Registered admin = register();
        for (int i = 0; i < 3; i++) {
            assertThat(errorCode(login(admin.email(), "wrong-password"))).isEqualTo("LOGIN_FAILED");
        }
        // 비밀번호를 다시 맞히고 임시 토큰을 새로 받아도 횟수는 이어진다
        MvcResult fourth = verify(pending(admin.email()), wrongCode(admin.secret()));
        assertThat((Integer) read(fourth, "$.error.details.failureCount")).isEqualTo(4);
        Cookie pending = pending(admin.email());

        MvcResult fifth = verify(pending, wrongCode(admin.secret()));

        assertThat(errorCode(fifth)).isEqualTo("LOGIN_LOCKED");
        assertThat((String) read(fifth, "$.error.details.lockedUntil")).isNotBlank();
        assertThat(errorCode(verify(pending, code(admin.secret(), 0)))).isEqualTo("LOGIN_LOCKED");
        assertThat(errorCode(recover(pending, admin.recoveryCodes().get(0)))).isEqualTo("LOGIN_LOCKED");
        assertThat(errorCode(send(post("/api/auth/otp/setup"), null, pending))).isEqualTo("LOGIN_LOCKED");
        assertThat(errorCode(login(admin.email(), PASSWORD))).isEqualTo("LOGIN_LOCKED");
    }

    @Test
    void codeFailures_thenPasswordAgain_doNotReset() throws Exception {
        Registered admin = register();
        for (int i = 1; i <= 4; i++) {
            MvcResult result = verify(pending(admin.email()), wrongCode(admin.secret()));
            assertThat((Integer) read(result, "$.error.details.failureCount")).isEqualTo(i);
        }
        assertThat(errorCode(login(admin.email(), "wrong-password"))).isEqualTo("LOGIN_LOCKED");
    }

    @Test
    void expiredPendingToken_isRejected() throws Exception {
        Registered admin = register();
        Cookie pending = pending(admin.email());
        time().advance(Duration.ofMinutes(11));

        assertThat(errorCode(verify(pending, code(admin.secret(), 0)))).isEqualTo("OTP_SESSION_EXPIRED");
        assertThat(errorCode(verify(new Cookie("OTP_PENDING", ""), "000000"))).isEqualTo("OTP_SESSION_EXPIRED");
        assertThat(errorCode(send(post("/api/auth/otp/verify"), "{\"code\":\"000000\"}")))
                .isEqualTo("OTP_SESSION_EXPIRED");
    }

    @Test
    void pendingToken_isRejected_afterPasswordChange_orSuspension() throws Exception {
        Registered admin = register();
        Cookie beforeChange = pending(admin.email());
        jdbc.update("UPDATE tb_user SET credentials_changed_at = ? WHERE user_id = ?",
                java.sql.Timestamp.from(clock.instant()), admin.userId());
        assertThat(errorCode(verify(beforeChange, code(admin.secret(), 0)))).isEqualTo("OTP_SESSION_EXPIRED");

        Cookie beforeSuspension = pending(admin.email());
        jdbc.update("UPDATE tb_user SET user_status = 'SUSPENDED' WHERE user_id = ?", admin.userId());
        assertThat(errorCode(verify(beforeSuspension, code(admin.secret(), 0)))).isEqualTo("OTP_SESSION_EXPIRED");
    }

    @Test
    void passwordOnlyToken_cannotStartSetup_whenRegistered() throws Exception {
        Registered admin = register();
        Cookie pending = pending(admin.email());

        assertThat(errorCode(send(post("/api/auth/otp/setup"), null, pending))).isEqualTo("FORBIDDEN");
        assertThat(errorCode(send(post("/api/auth/otp/setup/confirm"), "{\"code\":\"000000\"}", pending)))
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void registration_replacesSecret_issuesTenHashedRecoveryCodes_andRevokesRefreshTokens() throws Exception {
        otpEnabled(false);
        String email = newAdmin();
        login(email, PASSWORD);
        assertThat(refreshTokenCount(lastUserId())).isEqualTo(1);
        otpEnabled(true);
        Cookie pending = pending(email);
        MvcResult setup = send(post("/api/auth/otp/setup"), null, pending);
        String secret = read(setup, "$.data.secretKey");
        assertThat((String) read(setup, "$.data.otpauthUri")).startsWith("otpauth://totp/Delivery:")
                .contains("issuer=Delivery", "period=30", "digits=6", "algorithm=SHA1");

        MvcResult result = send(post("/api/auth/otp/setup/confirm"), "{\"code\":\"%s\"}".formatted(code(secret, 0)),
                pending);

        assertThat(status(result)).isEqualTo(200);
        assertThat(result.getResponse().getCookie("ACCESS_TOKEN")).isNotNull();
        assertThat((String) read(result, "$.data.user.userRole")).isEqualTo("ADMIN");
        List<String> codes = read(result, "$.data.recoveryCodes");
        assertThat(codes).hasSize(10).doesNotHaveDuplicates()
                .allMatch(code -> code.matches("[2-9A-HJKMNP-Z]{4}-[2-9A-HJKMNP-Z]{4}"));
        Long userId = lastUserId();
        assertThat(refreshTokenCount(userId)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_user_otp_recovery_code WHERE user_id = ? AND used_yn = 'N'",
                userId)).isEqualTo(10);
        for (String stored : jdbc.queryForList(
                "SELECT recovery_code_hash FROM tb_user_otp_recovery_code WHERE user_id = ?", String.class, userId)) {
            assertThat(stored.matches("[0-9a-f]{64}")).isTrue();
        }
        String storedSecret = jdbc.queryForObject("SELECT otp_secret_enc FROM tb_user_otp WHERE user_id = ?",
                String.class, userId);
        assertThat(storedSecret.startsWith("v1:") && !storedSecret.contains(secret)).isTrue();
        assertThat(count("SELECT count(*) FROM tb_admin_audit_log WHERE admin_user_id = ? "
                + "AND audit_action = 'OTP_REGISTER' AND audit_detail IS NULL", userId)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_idempotency_key WHERE user_id = ?", userId)).isZero();
    }

    @Test
    void recoveryCode_isSingleUse_andAbandonedSetupKeepsOldConnection() throws Exception {
        Registered admin = register();
        String recovery = admin.recoveryCodes().get(0);
        long successBefore = successCount(admin.userId());
        Cookie pending = pending(admin.email());

        // 대소문자·하이픈·공백은 무시한다
        MvcResult result = recover(pending, " " + recovery.toLowerCase().replace("-", " ") + " ");

        assertThat(status(result)).isEqualTo(200);
        assertThat((String) read(result, "$.data.otpStep")).isEqualTo("SETUP");
        assertNoLoginCookies(result);
        assertThat(successCount(admin.userId())).isEqualTo(successBefore);
        assertThat(count("SELECT count(*) FROM tb_admin_audit_log WHERE admin_user_id = ? "
                + "AND audit_action = 'OTP_RECOVERY'", admin.userId())).isEqualTo(1);
        Cookie recovered = result.getResponse().getCookie("OTP_PENDING");
        assertThat(status(send(post("/api/auth/otp/setup"), null, recovered))).isEqualTo(200);

        // 새 연결을 그만두면 기존 인증 앱이 그대로 통한다
        assertThat(errorCode(recover(pending(admin.email()), recovery))).isEqualTo("OTP_MISMATCH");
        assertThat(status(verify(pending(admin.email()), code(admin.secret(), 0)))).isEqualTo(200);
    }

    @Test
    void recoveredSetup_replacesSecretAndCodes_andItsTokenCannotBeReused() throws Exception {
        Registered admin = register();
        Cookie recovered = recover(pending(admin.email()), admin.recoveryCodes().get(0))
                .getResponse().getCookie("OTP_PENDING");
        String next = read(send(post("/api/auth/otp/setup"), null, recovered), "$.data.secretKey");

        MvcResult result = send(post("/api/auth/otp/setup/confirm"), "{\"code\":\"%s\"}".formatted(code(next, 0)),
                recovered);

        assertThat(status(result)).isEqualTo(200);
        assertThat(errorCode(send(post("/api/auth/otp/setup"), null, recovered))).isEqualTo("OTP_SESSION_EXPIRED");
        time().advance(Duration.ofSeconds(90));
        assertThat(errorCode(verify(pending(admin.email()), code(admin.secret(), 0)))).isEqualTo("OTP_MISMATCH");
        assertThat(errorCode(recover(pending(admin.email()), admin.recoveryCodes().get(1))))
                .isEqualTo("OTP_MISMATCH");
        assertThat(status(verify(pending(admin.email()), code(next, 0)))).isEqualTo(200);
    }

    @Test
    void loggedInAdmin_canRegisterOnlyOnce_andKeepsSessions() throws Exception {
        otpEnabled(false);
        String email = newAdmin();
        Cookie access = login(email, PASSWORD).getResponse().getCookie("ACCESS_TOKEN");
        assertThat((Boolean) read(send(get("/api/admin/otp"), null, access), "$.data.registered")).isFalse();
        String secret = read(send(post("/api/admin/otp/setup"), null, access), "$.data.secretKey");

        MvcResult result = send(post("/api/admin/otp/confirm"), "{\"code\":\"%s\"}".formatted(code(secret, 0)),
                access);

        assertThat(status(result)).isEqualTo(200);
        assertThat((List<?>) read(result, "$.data.recoveryCodes")).hasSize(10);
        assertNoLoginCookies(result);
        assertThat(refreshTokenCount(lastUserId())).isEqualTo(1);
        assertThat((Boolean) read(send(get("/api/admin/otp"), null, access), "$.data.registered")).isTrue();
        assertThat(errorCode(send(post("/api/admin/otp/setup"), null, access))).isEqualTo("FORBIDDEN");
        assertThat(errorCode(send(post("/api/admin/otp/confirm"), "{\"code\":\"000000\"}", access)))
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void verifyWithoutCsrf_isRejected() throws Exception {
        Cookie pending = pending(newAdmin());

        MvcResult result = mockMvc.perform(post("/api/auth/otp/setup").cookie(pending)).andReturn();

        assertThat(errorCode(result)).isEqualTo("CSRF_INVALID");
    }

    @Test
    void concurrentSameCode_succeedsOnlyOnce() throws Exception {
        Registered admin = register();
        Cookie pending = pending(admin.email());
        String code = code(admin.secret(), 0);
        long successBefore = successCount(admin.userId());

        List<String> codes = runTogether(20, () -> errorCode(verify(pending, code)));

        assertThat(codes).filteredOn(NO_CODE::equals).hasSize(1);
        assertThat(codes).doesNotContain("INTERNAL_ERROR");
        assertThat(successCount(admin.userId())).isEqualTo(successBefore + 1);
    }

    @Test
    void concurrentWrongCodes_neverExceedLockThreshold_norExhaustConnections() throws Exception {
        Registered admin = register();
        Cookie pending = pending(admin.email());
        String wrong = wrongCode(admin.secret());
        long before = mismatchCount(admin.userId());

        // 커넥션 풀(기본 10)보다 많은 요청을 한꺼번에 보내도 30초 대기(커넥션 고갈) 없이 끝나야 한다
        long started = System.nanoTime();
        List<String> codes = new ArrayList<>();
        for (int round = 0; round < 8; round++) {
            codes.addAll(runTogether(20, () -> errorCode(verify(pending, wrong))));
        }

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(25));
        assertThat(codes).isSubsetOf("OTP_MISMATCH", "REQUEST_IN_PROGRESS", "LOGIN_LOCKED");
        assertThat(mismatchCount(admin.userId()) - before).isEqualTo(5);
        assertThat(errorCode(verify(pending, code(admin.secret(), 0)))).isEqualTo("LOGIN_LOCKED");
    }

    private interface Call {
        String run() throws Exception;
    }

    private static List<String> runTogether(int threads, Call call) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return call.run();
                }));
            }
            start.countDown();
            List<String> results = new ArrayList<>();
            for (Future<String> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }
}
