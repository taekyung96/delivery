package com.delivery.auth.service.impl;

import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.repository.RefreshTokenRepository;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.member.entity.MemberRole;
import com.delivery.member.entity.SocialProvider;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberSummaryVo;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 간편 로그인(loginSocial)의 조회·자동 가입·동시 첫 로그인 경합 처리 분기를 확인한다.
 */
class AuthServiceImplTest {

    private static final OAuthUserInfo KAKAO_INFO = new OAuthUserInfo(SocialProvider.KAKAO, "kakao-1", "닉네임");

    private final MemberService memberService = mock(MemberService.class);
    private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
    private final JwtProvider jwtProvider = mock(JwtProvider.class);
    private final JwtProperties jwtProperties = mock(JwtProperties.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-16T00:00:00Z"), ZoneOffset.UTC);
    private final AuthServiceImpl authService = new AuthServiceImpl(
            memberService, refreshTokenRepository, jwtProvider, jwtProperties, passwordEncoder, clock);

    /** issueTokens가 참조하는 회원 요약·JWT 발급·Refresh TTL을 세팅한다. */
    private void stubIssueTokens(Long memberId) {
        when(memberService.findSummary(memberId))
                .thenReturn(Optional.of(new MemberSummaryVo(memberId, "닉네임", MemberRole.CUSTOMER)));
        when(jwtProperties.refreshTokenTtl()).thenReturn(Duration.ofDays(14));
        when(jwtProvider.createAccessToken(memberId, MemberRole.CUSTOMER)).thenReturn("access-token");
    }

    @Test
    void loginSocial_existingSocialMember_doesNotRegister() {
        when(memberService.findMemberIdBySocial(SocialProvider.KAKAO, "kakao-1")).thenReturn(Optional.of(1L));
        stubIssueTokens(1L);

        AuthTokens tokens = authService.loginSocial(KAKAO_INFO);

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        verify(memberService, never()).registerSocialCustomer(any(), any(), any());
    }

    @Test
    void loginSocial_newSocialMember_registersThenIssuesTokens() {
        when(memberService.findMemberIdBySocial(SocialProvider.KAKAO, "kakao-1")).thenReturn(Optional.empty());
        when(memberService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", "닉네임")).thenReturn(2L);
        stubIssueTokens(2L);

        AuthTokens tokens = authService.loginSocial(KAKAO_INFO);

        assertThat(tokens.accessToken()).isEqualTo("access-token");
        verify(memberService).registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", "닉네임");
    }

    @Test
    void loginSocial_concurrentFirstLogin_reFindsMemberAndIssuesTokens() {
        // 첫 조회는 없음 → 가입 시도 → 유니크 제약 위반(동시에 다른 탭이 먼저 가입) → 다시 조회하면 있음
        when(memberService.findMemberIdBySocial(SocialProvider.KAKAO, "kakao-1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(3L));
        when(memberService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", "닉네임"))
                .thenThrow(new DataIntegrityViolationException("social_account_provider_provider_user_id_uk"));
        stubIssueTokens(3L);

        AuthTokens tokens = authService.loginSocial(KAKAO_INFO);

        assertThat(tokens.accessToken()).isEqualTo("access-token");
    }
}
