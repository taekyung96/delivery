package com.delivery.auth;

import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterRequestVo;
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

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private String registerOwner() {
        String email = "lockout-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.registerOwner(
                new OwnerRegisterRequestVo(email, PASSWORD, "잠금 테스트 사장님"));
        createdUserIds.add(response.userId());
        return email;
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn();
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
