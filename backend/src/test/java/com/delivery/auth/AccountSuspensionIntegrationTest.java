package com.delivery.auth;

import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 계정 정지·해제(A1)와 Access 토큰 즉시 무효화(A2)를 실제 DB로 확인한다.
 * 로그인·정지마다 이력·토큰 폐기가 즉시 커밋되므로 {@code @Transactional}을 붙이지 않고 데이터를 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class AccountSuspensionIntegrationTest {

    private static final String PASSWORD = "SuspendPw1!Aa";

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
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private String registerOwner() {
        String email = "suspend-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, PASSWORD, "정지 테스트 사장님");
        createdUserIds.add(response.userId());
        return email;
    }

    /**
     * 운영자 계정을 만든다. createAdminIfAbsent는 S3에 따라 항상 최초 변경 필수로 만들지만, 이 테스트는
     * 정지·정지 해제(A1)가 목적이라 관리자 API를 바로 호출할 수 있게 그 표시를 미리 꺼 둔다.
     */
    private String registerAdmin() {
        String email = "suspend-admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "AdminSuspend1!");
        Long adminId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(adminId);
        jdbcTemplate.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", adminId);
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

    private MvcResult suspend(Long targetUserId, Cookie adminAccess) throws Exception {
        return mockMvc.perform(post("/api/admin/users/" + targetUserId + "/suspend").with(csrf()).cookie(adminAccess))
                .andReturn();
    }

    private MvcResult activate(Long targetUserId, Cookie adminAccess) throws Exception {
        return mockMvc.perform(post("/api/admin/users/" + targetUserId + "/activate").with(csrf()).cookie(adminAccess))
                .andReturn();
    }

    @Test
    void suspend_existingAccessToken_rejectedImmediately_thenLoginBehaviorChanges_thenActivateRestoresLogin() throws Exception {
        String ownerEmail = registerOwner();
        Long ownerId = createdUserIds.get(createdUserIds.size() - 1);
        String adminEmail = registerAdmin();
        Cookie adminAccess = cookie(login(adminEmail, "AdminSuspend1!"), "ACCESS_TOKEN");
        Cookie ownerAccess = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        // 정지 전에는 정상 동작한다
        mockMvc.perform(get("/api/auth/me").cookie(ownerAccess)).andExpect(status().isOk());

        // A2 비교는 초 단위라, 로그인과 정지가 같은 초 안에 일어나면 옛 토큰도 "같은 초 발급"으로 보여
        // 구분이 안 된다 — 1초 이상 차이나게 만들어 경계를 확실히 한다
        Thread.sleep(1100);
        MvcResult suspendResult = suspend(ownerId, adminAccess);
        assertThat(suspendResult.getResponse().getStatus()).isEqualTo(200);

        // A2: 정지 전에 발급된 Access 토큰은 즉시 무효화된다
        mockMvc.perform(get("/api/auth/me").cookie(ownerAccess))
                .andExpect(status().isUnauthorized());

        // 비밀번호가 맞아도 정지된 계정이면 ACCOUNT_SUSPENDED (A1)
        MvcResult correctPasswordLogin = login(ownerEmail, PASSWORD);
        assertThat(correctPasswordLogin.getResponse().getStatus()).isEqualTo(403);
        assertThat(correctPasswordLogin.getResponse().getContentAsString()).contains("ACCOUNT_SUSPENDED");
        assertThat(countSuspendedAttempts(ownerId)).isEqualTo(1);

        // 틀린 비밀번호면 정지 여부와 무관하게 일반 로그인 실패로 보여 계정 상태를 들키지 않는다
        MvcResult wrongPasswordLogin = login(ownerEmail, "wrong-password");
        assertThat(wrongPasswordLogin.getResponse().getStatus()).isEqualTo(401);
        assertThat(wrongPasswordLogin.getResponse().getContentAsString())
                .contains("LOGIN_FAILED")
                .doesNotContain("ACCOUNT_SUSPENDED")
                .doesNotContain("SUSPENDED");

        // 정지를 풀면 다시 로그인된다
        MvcResult activateResult = activate(ownerId, adminAccess);
        assertThat(activateResult.getResponse().getStatus()).isEqualTo(200);
        MvcResult afterActivateLogin = login(ownerEmail, PASSWORD);
        assertThat(afterActivateLogin.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void suspend_targetNotOwner_rejectedAsForbidden() throws Exception {
        String customerEmail = "suspend-customer-" + UUID.randomUUID();
        Long customerId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('손님', 'CUSTOMER') RETURNING user_id", Long.class);
        createdUserIds.add(customerId);
        String adminEmail = registerAdmin();
        Cookie adminAccess = cookie(login(adminEmail, "AdminSuspend1!"), "ACCESS_TOKEN");

        MvcResult result = suspend(customerId, adminAccess);

        assertThat(result.getResponse().getStatus()).isEqualTo(403);
        assertThat(result.getResponse().getContentAsString()).contains("FORBIDDEN");
    }

    @Test
    void suspend_adminCannotSuspendSelf() throws Exception {
        String adminEmail = registerAdmin();
        Long adminId = createdUserIds.get(createdUserIds.size() - 1);
        Cookie adminAccess = cookie(login(adminEmail, "AdminSuspend1!"), "ACCESS_TOKEN");

        MvcResult result = suspend(adminId, adminAccess);

        assertThat(result.getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void socialCustomerSuspended_loginSocialRejected_noTokensIssued() {
        String providerUserId = "kakao-" + UUID.randomUUID();
        OAuthUserInfo info = new OAuthUserInfo(SocialProvider.KAKAO, providerUserId, "정지손님");
        LoginClientInfo clientInfo = new LoginClientInfo("127.0.0.1", "test-agent");
        // 첫 로그인으로 가입시킨 뒤 바로 정지한다
        authService.loginSocial(info, clientInfo);
        Long customerId = userService.findUserIdBySocial(SocialProvider.KAKAO, providerUserId).orElseThrow();
        createdUserIds.add(customerId);
        jdbcTemplate.update("UPDATE tb_user SET user_status = 'SUSPENDED' WHERE user_id = ?", customerId);

        // 정지된 손님은 간편 로그인도 거부된다 (A1) — OAuth2LoginSuccessHandler가 이 예외를 잡아
        // /login?error=social로 리다이렉트하고 토큰을 내리지 않는다 (OAuth2LoginSuccessHandlerTest가 그 경로를 검증)
        assertThatThrownBy(() -> authService.loginSocial(info, clientInfo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_SUSPENDED);
        assertThat(countSuspendedAttempts(customerId)).isEqualTo(1);
    }

    /** 정지된 계정의 로그인 시도로 남은 이력 수. */
    private int countSuspendedAttempts(Long userId) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM tb_user_login_history"
                + " WHERE user_id = ? AND success_yn = 'N' AND failure_reason = 'SUSPENDED'", Integer.class, userId);
    }
}
