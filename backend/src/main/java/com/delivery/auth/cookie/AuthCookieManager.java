package com.delivery.auth.cookie;

import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.vo.AuthTokens;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Access·Refresh 토큰 쿠키를 내려주고 지운다. HttpOnly·SameSite=Lax (ADR 0006).
 */
@Component
@RequiredArgsConstructor
public class AuthCookieManager {

    public static final String ACCESS_TOKEN = "ACCESS_TOKEN";
    public static final String REFRESH_TOKEN = "REFRESH_TOKEN";
    /** Refresh 쿠키는 재발급·로그아웃 요청에만 실리게 경로를 제한한다 (ADR 0016). */
    public static final String REFRESH_TOKEN_PATH = "/api/auth";

    private final JwtProperties jwtProperties;
    private final AuthCookieProperties authCookieProperties;

    public void addTokens(HttpServletResponse response, AuthTokens tokens) {
        add(response, ACCESS_TOKEN, tokens.accessToken(), "/", jwtProperties.accessTokenTtl());
        add(response, REFRESH_TOKEN, tokens.refreshToken(), REFRESH_TOKEN_PATH, jwtProperties.refreshTokenTtl());
    }

    public void clear(HttpServletResponse response) {
        add(response, ACCESS_TOKEN, "", "/", Duration.ZERO);
        add(response, REFRESH_TOKEN, "", REFRESH_TOKEN_PATH, Duration.ZERO);
    }

    private void add(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(authCookieProperties.secure())
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
