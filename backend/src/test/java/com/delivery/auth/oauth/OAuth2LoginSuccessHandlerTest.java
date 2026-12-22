package com.delivery.auth.oauth;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.cookie.AuthCookieProperties;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.UserSummaryVo;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 간편 로그인 성공 핸들러: 토큰 쿠키 발급 + "/" 리다이렉트, 실패 시 /login?error=social 리다이렉트를 확인한다.
 */
class OAuth2LoginSuccessHandlerTest {

    private final AuthService authService = mock(AuthService.class);
    private final AuthCookieManager authCookieManager = new AuthCookieManager(
            new JwtProperties("secret", Duration.ofMinutes(30), Duration.ofDays(14)),
            new AuthCookieProperties(false));
    private final OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(authService, authCookieManager);

    private OAuth2AuthenticationToken kakaoToken() {
        Map<String, Object> attributes = Map.of(
                "id", 12345L,
                "kakao_account", Map.of("profile", Map.of("nickname", "닉네임")));
        DefaultOAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")), attributes, "id");
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "kakao");
    }

    @Test
    void onAuthenticationSuccess_setsTokenCookies_andRedirectsHome() throws Exception {
        AuthTokens tokens = new AuthTokens("access-token", "refresh-token", java.time.Duration.ofMinutes(30),
                new UserSummaryVo(1L, "닉네임", UserRole.CUSTOMER, null, null));
        when(authService.loginSocial(any(), any())).thenReturn(tokens);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, kakaoToken());

        assertThat(response.getCookie(AuthCookieManager.ACCESS_TOKEN).getValue()).isEqualTo("access-token");
        assertThat(response.getCookie(AuthCookieManager.REFRESH_TOKEN).getValue()).isEqualTo("refresh-token");
        assertThat(response.getRedirectedUrl()).isEqualTo("/");
    }

    @Test
    void onAuthenticationSuccess_authServiceThrows_redirectsToLoginError() throws Exception {
        when(authService.loginSocial(any(), any())).thenThrow(new RuntimeException("실패"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, kakaoToken());

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?error=social");
        assertThat(response.getCookie(AuthCookieManager.ACCESS_TOKEN)).isNull();
    }
}
