package com.delivery.auth;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.support.TestTags;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import jakarta.servlet.http.Cookie;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 비밀번호 변경(A2·A3)과 변경 강제·90일 만료(S2·S3, D3)를 실제 DB로 확인한다.
 * 로그인·변경마다 이력이 REQUIRES_NEW/자체 트랜잭션으로 즉시 커밋되므로 {@code @Transactional}을 붙이지 않고
 * 테스트가 만든 데이터를 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class PasswordChangeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtProvider jwtProvider;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private String registerOwner(String password) {
        String email = "pwchange-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(
                email, password, "비밀번호 변경 테스트 사장님");
        createdUserIds.add(response.userId());
        return email;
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

    private MvcResult changePassword(Cookie accessCookie, String currentPassword, String newPassword) throws Exception {
        return mockMvc.perform(post("/api/auth/password").with(csrf()).cookie(accessCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}"
                                .formatted(currentPassword, newPassword)))
                .andReturn();
    }

    @Test
    void changePassword_happyPath_newCookiesWork_oldAccessToken401_oldRefreshTokenRejected() throws Exception {
        String email = registerOwner("InitPass0!Aa");
        MvcResult loginResult = login(email, "InitPass0!Aa");
        Cookie oldAccess = cookie(loginResult, "ACCESS_TOKEN");
        Cookie oldRefresh = cookie(loginResult, "REFRESH_TOKEN");

        // A2 비교는 초 단위라, 로그인과 변경이 같은 초 안에 일어나면(테스트가 매우 빠르게 실행됨) 옛 토큰도
        // "같은 초에 발급된 토큰"으로 보여 구분이 안 된다 — 실제로 1초 이상 차이나게 만들어 경계를 확실히 한다
        Thread.sleep(1100);
        MvcResult changeResult = changePassword(oldAccess, "InitPass0!Aa", "ChangedOk1!Bb");
        assertThat(changeResult.getResponse().getStatus()).isEqualTo(200);
        Cookie newAccess = cookie(changeResult, "ACCESS_TOKEN");
        Cookie newRefresh = cookie(changeResult, "REFRESH_TOKEN");
        assertThat(newAccess.getValue()).isNotEqualTo(oldAccess.getValue());
        assertThat(newRefresh.getValue()).isNotEqualTo(oldRefresh.getValue());

        // A2: 비밀번호를 바꾸기 전에 발급된 옛 Access 토큰은 즉시 무효화된다
        mockMvc.perform(get("/api/auth/me").cookie(oldAccess))
                .andExpect(status().isUnauthorized());
        // 옛 Refresh 토큰도 전부 폐기된다
        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(oldRefresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_REFRESH_TOKEN"));

        // 새 토큰은 정상 동작한다
        mockMvc.perform(get("/api/auth/me").cookie(newAccess))
                .andExpect(status().isOk());
        assertThat(mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(newRefresh)).andReturn()
                .getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void changePassword_reuseOfLast3Rejected_4thOldestAccepted() throws Exception {
        String initial = "InitPass0!Aa";
        String pw1 = "ChangeOne1!Aa";
        String pw2 = "ChangeTwo2!Bb";
        String pw3 = "ChangeThr3!Cc";
        String pw4 = "ChangeFou4!Dd";
        String email = registerOwner(initial);
        Cookie access = cookie(login(email, initial), "ACCESS_TOKEN");

        access = cookie(changePassword(access, initial, pw1), "ACCESS_TOKEN");
        access = cookie(changePassword(access, pw1, pw2), "ACCESS_TOKEN");
        access = cookie(changePassword(access, pw2, pw3), "ACCESS_TOKEN");
        access = cookie(changePassword(access, pw3, pw4), "ACCESS_TOKEN");

        // 최근 3개(pw3·pw2·pw1) 재사용은 거부된다
        assertThat(changePassword(access, pw4, pw3).getResponse().getContentAsString()).contains("PASSWORD_REUSED");
        assertThat(changePassword(access, pw4, pw2).getResponse().getContentAsString()).contains("PASSWORD_REUSED");
        assertThat(changePassword(access, pw4, pw1).getResponse().getContentAsString()).contains("PASSWORD_REUSED");

        // 4번째로 오래된(최초 등록) 비밀번호는 최근 3개 밖이라 다시 쓸 수 있다
        MvcResult accepted = changePassword(access, pw4, initial);
        assertThat(accepted.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void changePassword_fourWrongCurrentPasswords_sessionStillWorks_fifthInvalidatesSession_thenNormalLoginStillWorks()
            throws Exception {
        String email = registerOwner("InitPass0!Aa");
        MvcResult loginResult = login(email, "InitPass0!Aa");
        Cookie access = cookie(loginResult, "ACCESS_TOKEN");
        Cookie refresh = cookie(loginResult, "REFRESH_TOKEN");
        // A2 비교는 초 단위라, 로그인과 5번째 대입 실패가 같은 초 안에 일어나면 구분이 안 된다 — 1초 이상 벌린다
        Thread.sleep(1100);

        for (int i = 0; i < 4; i++) {
            MvcResult result = changePassword(access, "wrong-current", "ChangedOk1!Bb");
            assertThat(result.getResponse().getStatus()).isEqualTo(400);
            assertThat(result.getResponse().getContentAsString()).contains("CURRENT_PASSWORD_MISMATCH");
        }
        // 4번까지는 세션이 멀쩡하다 — 탈취한 쿠키로 대입해 보는 사람이 계속 시도할 수 있다는 뜻이기도 해서
        // 5번째에는 비밀번호를 바꾸지 않고도 토큰을 무효화해야 한다
        mockMvc.perform(get("/api/auth/me").cookie(access)).andExpect(status().isOk());

        // 5번째 불일치 — 로그인 잠금 우회(탈취한 세션 쿠키로 현재 비밀번호 대입) 차단: 비밀번호는 그대로 두고
        // 이 세션(Access·Refresh 토큰)을 즉시 끊는다
        MvcResult fifth = changePassword(access, "wrong-current", "ChangedOk1!Bb");
        assertThat(fifth.getResponse().getStatus()).isEqualTo(401);
        assertThat(fifth.getResponse().getContentAsString()).contains("UNAUTHORIZED");

        mockMvc.perform(get("/api/auth/me").cookie(access)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_REFRESH_TOKEN"));

        // 이메일 해시 기준 로그인 잠금(D1, 5회 연속 실패)과는 완전히 별개의 계수라, 올바른 비밀번호로 다시
        // 로그인하면 잠기지 않고 바로 된다
        MvcResult reLogin = login(email, "InitPass0!Aa");
        assertThat(reLogin.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void changePassword_sameAsCurrent_rejected() throws Exception {
        String email = registerOwner("InitPass0!Aa");
        Cookie access = cookie(login(email, "InitPass0!Aa"), "ACCESS_TOKEN");

        MvcResult result = changePassword(access, "InitPass0!Aa", "InitPass0!Aa");

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("PASSWORD_SAME_AS_CURRENT");
    }

    @Test
    void changePassword_weakNewPassword_rejectedByPolicy() throws Exception {
        String email = registerOwner("InitPass0!Aa");
        Cookie access = cookie(login(email, "InitPass0!Aa"), "ACCESS_TOKEN");

        MvcResult result = changePassword(access, "InitPass0!Aa", "qwer1234");

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("PASSWORD_POLICY_VIOLATION");
    }

    @Test
    void passwordExpired_loginReturnsExpiredReason_blocksProtectedEndpoint_meAllowed_afterChangeWorks() throws Exception {
        String email = registerOwner("InitPass0!Aa");
        Long userId = createdUserIds.get(createdUserIds.size() - 1);
        jdbcTemplate.update(
                "UPDATE tb_user SET password_changed_at = now() - interval '91 days' WHERE user_id = ?", userId);

        MvcResult loginResult = login(email, "InitPass0!Aa");
        assertThat(loginResult.getResponse().getContentAsString()).contains("\"passwordChangeReason\":\"EXPIRED\"");
        Cookie access = cookie(loginResult, "ACCESS_TOKEN");

        // 변경 전에는 화이트리스트 밖 요청이 막힌다 (D3)
        mockMvc.perform(get("/api/owner/anything").cookie(access))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PASSWORD_CHANGE_REQUIRED"));
        // /api/auth/me는 예외적으로 허용된다
        mockMvc.perform(get("/api/auth/me").cookie(access)).andExpect(status().isOk());

        // 변경하면 다시 막힘 없이 쓸 수 있다
        MvcResult changeResult = changePassword(access, "InitPass0!Aa", "ChangedOk1!Bb");
        assertThat(changeResult.getResponse().getStatus()).isEqualTo(200);
        assertThat(changeResult.getResponse().getContentAsString()).contains("\"passwordChangeReason\":null");
        Cookie newAccess = cookie(changeResult, "ACCESS_TOKEN");
        // 더는 PASSWORD_CHANGE_REQUIRED로 막히지 않고, 매핑이 없는 경로라 404(NOT_FOUND)가 된다
        MvcResult afterChange = mockMvc.perform(get("/api/owner/anything").cookie(newAccess)).andReturn();
        assertThat(afterChange.getResponse().getStatus()).isEqualTo(404);
        assertThat(afterChange.getResponse().getContentAsString()).contains("\"code\":\"NOT_FOUND\"");
    }

    @Test
    void bypassAttempt_refreshWithChangeRequiredAccount_stillCarriesClaim() throws Exception {
        String email = registerOwner("InitPass0!Aa");
        Long userId = createdUserIds.get(createdUserIds.size() - 1);
        jdbcTemplate.update(
                "UPDATE tb_user SET password_changed_at = now() - interval '91 days' WHERE user_id = ?", userId);
        Cookie refresh = cookie(login(email, "InitPass0!Aa"), "REFRESH_TOKEN");

        MvcResult refreshed = mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refresh)).andReturn();

        assertThat(refreshed.getResponse().getStatus()).isEqualTo(200);
        Cookie refreshedAccess = cookie(refreshed, "ACCESS_TOKEN");
        AuthUser decoded = jwtProvider.parse(refreshedAccess.getValue()).orElseThrow();
        assertThat(decoded.passwordChangeRequired()).isTrue();
    }

    @Test
    void adminInitial_createdViaInitializerPath_hasInitialReason() throws Exception {
        String email = "admin-init-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "adminInitPass1!");
        createdUserIds.add(jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email)));

        MvcResult loginResult = login(email, "adminInitPass1!");

        assertThat(loginResult.getResponse().getContentAsString())
                .contains("\"passwordChangeReason\":\"INITIAL\"");
    }
}
