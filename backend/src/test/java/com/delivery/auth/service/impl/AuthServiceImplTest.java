package com.delivery.auth.service.impl;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.repository.PasswordSetupTokenRepository;
import com.delivery.auth.repository.RefreshTokenRepository;
import com.delivery.auth.repository.UserOtpRepository;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.user.entity.UserRole;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserStatus;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserAuthStatusVo;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.UserSummaryVo;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 간편 로그인(loginSocial)의 조회·자동 가입·동시 첫 로그인 경합 처리 분기를 확인한다.
 */
class AuthServiceImplTest {

    private static final OAuthUserInfo KAKAO_INFO = new OAuthUserInfo(SocialProvider.KAKAO, "kakao-1", "닉네임");
    private static final LoginClientInfo CLIENT_INFO = new LoginClientInfo("127.0.0.1", "test-agent");

    private final UserService userService = mock(UserService.class);
    private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
    private final PasswordSetupTokenRepository passwordSetupTokenRepository = mock(PasswordSetupTokenRepository.class);
    private final JwtProvider jwtProvider = mock(JwtProvider.class);
    private final JwtProperties jwtProperties = mock(JwtProperties.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-16T00:00:00Z"), ZoneOffset.UTC);
    private final LoginHistoryService loginHistoryService = mock(LoginHistoryService.class);
    private final IpAccessService ipAccessService = mock(IpAccessService.class);
    private final AuthServiceImpl authService = new AuthServiceImpl(
            userService, refreshTokenRepository, passwordSetupTokenRepository, jwtProvider, jwtProperties,
            passwordEncoder, clock, loginHistoryService, new LoginLockPolicy(loginHistoryService),
            new LoginIpLimiter(loginHistoryService, 30),
            mock(SystemSettingService.class), mock(UserOtpRepository.class), ipAccessService);

    /** issueTokens가 참조하는 회원 요약·JWT 발급·Refresh TTL을 세팅한다. loginSocial은 계정 상태도 먼저 본다 (A1). */
    private void stubIssueTokens(Long userId) {
        when(userService.findSummary(userId))
                .thenReturn(Optional.of(new UserSummaryVo(userId, "닉네임", UserRole.CUSTOMER, null, null)));
        when(userService.findAuthStatus(userId))
                .thenReturn(Optional.of(new UserAuthStatusVo(null, UserStatus.ACTIVE)));
        when(jwtProperties.refreshTokenTtl()).thenReturn(Duration.ofDays(14));
        when(jwtProperties.accessTokenTtl()).thenReturn(Duration.ofMinutes(30));
        when(jwtProvider.createAccessToken(userId, UserRole.CUSTOMER, false, Duration.ofMinutes(30)))
                .thenReturn("access-token");
    }

    @Test
    void loginSocial_existingSocialUser_doesNotRegister() {
        when(userService.findUserIdBySocial(SocialProvider.KAKAO, "kakao-1")).thenReturn(Optional.of(1L));
        stubIssueTokens(1L);

        AuthTokens tokens = authService.loginSocial(KAKAO_INFO, CLIENT_INFO);

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        verify(userService, never()).registerSocialCustomer(any(), any(), any());
    }

    @Test
    void loginSocial_newSocialUser_registersThenIssuesTokens() {
        when(userService.findUserIdBySocial(SocialProvider.KAKAO, "kakao-1")).thenReturn(Optional.empty());
        when(userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", "닉네임")).thenReturn(2L);
        stubIssueTokens(2L);

        AuthTokens tokens = authService.loginSocial(KAKAO_INFO, CLIENT_INFO);

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        verify(userService).registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", "닉네임");
    }

    @Test
    void loginSocial_concurrentFirstLogin_reFindsUserAndIssuesTokens() {
        // 첫 조회는 없음 → 가입 시도 → 유니크 제약 위반(동시에 다른 탭이 먼저 가입) → 다시 조회하면 있음
        when(userService.findUserIdBySocial(SocialProvider.KAKAO, "kakao-1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(3L));
        when(userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", "닉네임"))
                .thenThrow(new DataIntegrityViolationException("tb_social_account_provider_provider_user_id_uk"));
        stubIssueTokens(3L);

        AuthTokens tokens = authService.loginSocial(KAKAO_INFO, CLIENT_INFO);

        assertThat(tokens.accessToken()).isEqualTo("access-token");
    }

    /** 허용하지 않은 IP면 비밀번호가 맞아도 토큰을 주지 않고 이력을 남긴다 (ADR 0045). */
    @Test
    void login_adminFromBlockedIp_recordsFailureAndRejects() {
        stubCredential(UserRole.ADMIN);
        doThrow(new BusinessException(ErrorCode.IP_NOT_ALLOWED)).when(ipAccessService).requireAllowed("127.0.0.1");

        assertThatThrownBy(() -> authService.login(new AuthLoginRequestVo("a@test.com", "pw"), CLIENT_INFO))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.IP_NOT_ALLOWED);

        verify(loginHistoryService).recordFailure(eq(5L), eq("hash"), eq(LoginType.EMAIL), eq("IP_BLOCKED"),
                eq(CLIENT_INFO), any());
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void login_owner_doesNotCheckIp() {
        stubCredential(UserRole.OWNER);
        stubIssueTokens(5L);
        when(loginHistoryService.findResetPoint("hash")).thenReturn(Optional.empty());

        authService.login(new AuthLoginRequestVo("a@test.com", "pw"), CLIENT_INFO);

        verifyNoInteractions(ipAccessService);
    }

    private void stubCredential(UserRole role) {
        when(userService.hashEmail("a@test.com")).thenReturn("hash");
        when(userService.findCredentialByEmail("a@test.com")).thenReturn(Optional.of(
                new UserCredentialVo(5L, "a@test.com", "encoded", role, UserStatus.ACTIVE)));
        when(passwordEncoder.matches("pw", "encoded")).thenReturn(true);
    }
}
