package com.delivery.auth;

import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.delivery.support.ConcurrentRequests.async;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 5회 연속 실패 잠금(S1, D1·D2)과 성공 시 이력·last_login_at 기록을 실제 DB로 확인한다.
 * 로그인마다 tb_user_login_history가 REQUIRES_NEW로 즉시 커밋되고 그 user_id가 실제로 존재해야 하므로
 * {@code @Transactional}을 붙이지 않는다 — 대신 테스트가 만든 회원·이력·토큰을 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class LoginLockoutIntegrationTest {

    private static final String PASSWORD = "password123";
    private static final Pattern LOCKED_UNTIL_PATTERN = Pattern.compile("\"lockedUntil\":\"([^\"]+)\"");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private LoginHistoryService loginHistoryService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private String registerOwner() {
        String email = "lockout-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, PASSWORD, "잠금 테스트 사장님");
        createdUserIds.add(response.userId());
        return email;
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn();
    }

    /**
     * 응답 JSON의 error.details.lockedUntil 값을 꺼내 마이크로초로 자른다. DB(timestamptz)는 마이크로초까지만
     * 저장하므로, DB에 한 번도 왕복하지 않은 최초 응답(자바 나노초)과 왕복한 이후 응답을 그대로 문자열로
     * 비교하면 나노초 꼬리 때문에 다르게 보일 수 있다 — "같은 순간인지"만 보면 되므로 마이크로초로 맞춘다.
     */
    private OffsetDateTime parseLockedUntil(MvcResult result) throws Exception {
        Matcher matcher = LOCKED_UNTIL_PATTERN.matcher(result.getResponse().getContentAsString());
        assertThat(matcher.find()).as("lockedUntil 없음").isTrue();
        return OffsetDateTime.parse(matcher.group(1)).truncatedTo(ChronoUnit.MICROS);
    }

    @Test
    void fiveConsecutiveFailures_locksLogin_sixthWithCorrectPassword_stillLocked() throws Exception {
        String email = registerOwner();

        for (int i = 0; i < 3; i++) {
            MvcResult result = login(email, "wrong-password");
            assertThat(result.getResponse().getStatus()).isEqualTo(401);
            assertThat(result.getResponse().getContentAsString()).contains("LOGIN_FAILED");
        }

        MvcResult fourth = login(email, "wrong-password");
        assertThat(fourth.getResponse().getStatus()).isEqualTo(401);
        assertThat(fourth.getResponse().getContentAsString())
                .contains("LOGIN_FAILED")
                .contains("\"failureCount\":4");

        MvcResult fifth = login(email, "wrong-password");
        assertThat(fifth.getResponse().getStatus()).isEqualTo(423);
        assertThat(fifth.getResponse().getContentAsString()).contains("LOGIN_LOCKED").contains("lockedUntil");

        // 잠금 중에는 맞는 비밀번호도 거부되고, 해제 시각은 연장되지 않는다
        MvcResult sixth = login(email, PASSWORD);
        assertThat(sixth.getResponse().getStatus()).isEqualTo(423);
        assertThat(sixth.getResponse().getContentAsString()).contains("LOGIN_LOCKED");
    }

    /** 동시에 보내도 순서대로 보낼 때와 같이 4번만 "틀렸다"는 답을 받는다. */
    @Test
    void concurrentFailures_neverExceedLimit() throws Exception {
        String email = registerOwner();

        List<CompletableFuture<MvcResult>> requests = Stream.generate(() -> async(() -> login(email, "wrong-password")))
                .limit(20).toList();

        assertThat(requests).extracting(request -> request.join().getResponse().getStatus())
                .containsOnly(401, 423)
                .filteredOn(status -> status == 401).hasSize(4);
        assertThat(login(email, PASSWORD).getResponse().getStatus()).isEqualTo(423);
    }

    /** 비밀번호를 비교하는 사이 잠기면 맞는 비밀번호도 거절한다. */
    @Test
    void correctPassword_isRejected_whenLockStartsDuringCheck() throws Exception {
        String email = registerOwner();
        String emailHash = userService.hashEmail(email);

        CompletableFuture<MvcResult> request = transactionTemplate.execute(tx -> {
            loginHistoryService.lockAttempts(emailHash);
            CompletableFuture<MvcResult> pending = async(() -> login(email, PASSWORD));
            awaitAdvisoryLockWait();
            jdbcTemplate.update("INSERT INTO tb_user_login_history (user_id, user_email_hash, login_type, success_yn, "
                    + "failure_reason, client_ip, created_at) VALUES (?, ?, 'EMAIL', 'N', 'LOCK_STARTED', '127.0.0.1', "
                    + "now())", createdUserIds.getFirst(), emailHash);
            return pending;
        });

        assertThat(request.join().getResponse().getStatus()).isEqualTo(423);
    }

    private void awaitAdvisoryLockWait() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (jdbcTemplate.queryForObject("SELECT count(*) FROM pg_locks WHERE locktype = 'advisory' AND NOT granted",
                    Integer.class) > 0) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("로그인 요청이 잠금을 기다리지 않았어요");
    }

    @Test
    void lockExpires_thenFiveMoreFailures_locksAgain() throws Exception {
        // 버그1(무차별 대입 우회) 재발 방지: 잠금이 풀리면 실패 수가 다시 0부터 세어져 5번 더 틀리면 또 잠겨야 한다
        String email = registerOwner();
        String emailHash = userService.hashEmail(email);

        for (int i = 0; i < 4; i++) {
            login(email, "wrong-password");
        }
        MvcResult fifth = login(email, "wrong-password");
        assertThat(fifth.getResponse().getStatus()).isEqualTo(423);

        // Clock을 되돌릴 수 없어 40분이 지난 것처럼 만든다. LOCK_STARTED 행만 되돌리면 그 전의
        // BAD_CREDENTIALS 4건이 기준점(되돌린 시각)보다 "나중"이 돼 버려 다시 세어지므로, 이 이메일의
        // 모든 행을 같이 뒤로 민다 — 실제로 시간이 지난 것과 같은 모양(상대 순서 그대로)을 만든다.
        jdbcTemplate.update("""
                UPDATE tb_user_login_history SET created_at = created_at - interval '40 minutes'
                WHERE user_email_hash = ?
                """, emailHash);

        for (int i = 0; i < 4; i++) {
            MvcResult result = login(email, "wrong-password");
            assertThat(result.getResponse().getStatus()).isEqualTo(401);
        }
        MvcResult relocked = login(email, "wrong-password");
        assertThat(relocked.getResponse().getStatus()).isEqualTo(423);
        assertThat(relocked.getResponse().getContentAsString()).contains("LOGIN_LOCKED").contains("lockedUntil");
    }

    @Test
    void duringLock_floodOfAttempts_allStayLocked_lockedUntilUnchanged() throws Exception {
        // 버그2(홍수 공격 우회) 재발 방지: 잠금 중에 많이 시도해도(10건 넘게) 해제 시각이 바뀌면 안 된다.
        // 기준값은 "잠금을 막 시작시킨" 5번째 응답(DB에 왕복하지 않은 자바 나노초 값)이 아니라, 이미 잠긴
        // 상태에서 받은 응답(DB에 저장된 LOCK_STARTED 행의 created_at을 그대로 읽어온 값)으로 잡는다 —
        // 그래야 모든 비교 대상이 같은 방식(DB 왕복, 마이크로초 정밀도)으로 계산돼 공정하게 비교된다.
        String email = registerOwner();

        for (int i = 0; i < 5; i++) {
            login(email, "wrong-password");
        }

        OffsetDateTime lockedUntil = null;
        for (int i = 0; i < 12; i++) {
            String password = (i % 2 == 0) ? "wrong-password" : PASSWORD;
            MvcResult result = login(email, password);
            assertThat(result.getResponse().getStatus()).isEqualTo(423);
            OffsetDateTime current = parseLockedUntil(result);
            if (lockedUntil == null) {
                lockedUntil = current;
            } else {
                assertThat(current).isEqualTo(lockedUntil);
            }
        }
    }

    @Test
    void unknownEmail_sameLockoutBehaviorAsKnownEmail() throws Exception {
        // D1: 가입되지 않은 이메일도 똑같이 잠겨서 응답만으로는 가입 여부를 알 수 없어야 한다
        String unknownEmail = "unknown-" + UUID.randomUUID() + "@test.com";

        for (int i = 0; i < 3; i++) {
            login(unknownEmail, "wrong-password");
        }
        MvcResult fourth = login(unknownEmail, "wrong-password");
        assertThat(fourth.getResponse().getStatus()).isEqualTo(401);
        assertThat(fourth.getResponse().getContentAsString())
                .contains("LOGIN_FAILED")
                .contains("\"failureCount\":4");

        MvcResult fifth = login(unknownEmail, "wrong-password");
        assertThat(fifth.getResponse().getStatus()).isEqualTo(423);
        assertThat(fifth.getResponse().getContentAsString()).contains("LOGIN_LOCKED").contains("lockedUntil");
    }

    @Test
    void afterThirtyMinutesPast_correctPassword_succeedsAndResetsFailures() throws Exception {
        String email = registerOwner();
        Long userId = createdUserIds.get(createdUserIds.size() - 1);
        String emailHash = userService.hashEmail(email);
        // Clock을 테스트에서 되돌릴 수 없어 잠금을 유발한 5연속 실패를 40분 전 시각으로 직접 넣는다
        OffsetDateTime old = OffsetDateTime.now().minusMinutes(40);
        for (int i = 0; i < 5; i++) {
            jdbcTemplate.update("""
                    INSERT INTO tb_user_login_history
                        (user_email_hash, login_type, success_yn, failure_reason, client_ip, created_at)
                    VALUES (?, 'EMAIL', 'N', 'BAD_CREDENTIALS', '127.0.0.1', ?)
                    """, emailHash, old.plusSeconds(i));
        }

        MvcResult result = login(email, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        Boolean hasLastLogin = jdbcTemplate.queryForObject(
                "SELECT last_login_at IS NOT NULL FROM tb_user WHERE user_id = ?", Boolean.class, userId);
        assertThat(hasLastLogin).isTrue();
        List<String> latestResult = jdbcTemplate.queryForList("""
                SELECT success_yn FROM tb_user_login_history
                WHERE user_email_hash = ? ORDER BY created_at DESC LIMIT 1
                """, String.class, emailHash);
        assertThat(latestResult).containsExactly("Y");
    }

    @Test
    void successfulLogin_recordsLastLoginAt_andSuccessHistoryRow() throws Exception {
        String email = registerOwner();
        Long userId = createdUserIds.get(createdUserIds.size() - 1);

        MvcResult result = login(email, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        Boolean hasLastLogin = jdbcTemplate.queryForObject(
                "SELECT last_login_at IS NOT NULL FROM tb_user WHERE user_id = ?", Boolean.class, userId);
        assertThat(hasLastLogin).isTrue();
        Long successCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM tb_user_login_history WHERE user_id = ? AND success_yn = 'Y'",
                Long.class, userId);
        assertThat(successCount).isEqualTo(1L);
    }

    @Test
    void loginSocial_success_recordsHistoryRow_andLastLoginAt() {
        String providerUserId = "kakao-" + UUID.randomUUID();
        OAuthUserInfo info = new OAuthUserInfo(SocialProvider.KAKAO, providerUserId, "카카오테스터");

        authService.loginSocial(info, new LoginClientInfo("127.0.0.1", "test-agent"));

        Long userId = userService.findUserIdBySocial(SocialProvider.KAKAO, providerUserId).orElseThrow();
        createdUserIds.add(userId);
        Boolean hasLastLogin = jdbcTemplate.queryForObject(
                "SELECT last_login_at IS NOT NULL FROM tb_user WHERE user_id = ?", Boolean.class, userId);
        assertThat(hasLastLogin).isTrue();
        Long successCount = jdbcTemplate.queryForObject("""
                SELECT count(*) FROM tb_user_login_history
                WHERE user_id = ? AND success_yn = 'Y' AND login_type = 'KAKAO'
                """, Long.class, userId);
        assertThat(successCount).isEqualTo(1L);
    }
}
