package com.delivery.auth.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 간편 로그인 실패 처리. 원인은 OAuth2 에러 코드만 남기고 /login?error=social로 돌려보낸다.
 */
@Slf4j
@Component
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    private static final String FAILURE_REDIRECT = "/login?error=social";

    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                         AuthenticationException exception) throws IOException {
        String errorCode = exception instanceof OAuth2AuthenticationException oauth2Exception
                && oauth2Exception.getError() != null
                ? oauth2Exception.getError().getErrorCode()
                : exception.getMessage();
        log.warn("간편 로그인 실패: {}", errorCode);
        redirectStrategy.sendRedirect(request, response, FAILURE_REDIRECT);
    }
}
