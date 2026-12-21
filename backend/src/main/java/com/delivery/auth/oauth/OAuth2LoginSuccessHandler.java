package com.delivery.auth.oauth;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 간편 로그인 성공 처리. 회원 조회·가입 후 JWT 쿠키를 내리고 "/"로 돌려보낸다 (ADR 0018).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final String FAILURE_REDIRECT = "/login?error=social";
    private static final String SUCCESS_REDIRECT = "/";

    private final AuthService authService;
    private final AuthCookieManager authCookieManager;
    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException {
        try {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            OAuthUserInfo userInfo = OAuthUserInfo.from(token.getAuthorizedClientRegistrationId(),
                    token.getPrincipal().getAttributes());
            AuthTokens tokens = authService.loginSocial(userInfo, LoginClientInfo.from(request));
            authCookieManager.addTokens(response, tokens);
            redirectStrategy.sendRedirect(request, response, SUCCESS_REDIRECT);
        } catch (Exception e) {
            // 토큰·코드·속성 맵은 남기지 않는다
            log.error("간편 로그인 처리에 실패했어요", e);
            redirectStrategy.sendRedirect(request, response, FAILURE_REDIRECT);
        }
    }
}
