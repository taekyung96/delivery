package com.delivery.auth.cookie;

import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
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

    /** 비밀번호만 통과한 상태의 임시 토큰. 로그인 쿠키가 아니다. */
    public static final String OTP_PENDING = "OTP_PENDING";

    private final JwtProperties jwtProperties;
    private final AuthCookieProperties authCookieProperties;

    public void addTokens(HttpServletResponse response, AuthTokens tokens) {
        addAccessToken(response, tokens.accessToken(), tokens.accessTokenTtl());
        addCookie(response, REFRESH_TOKEN, tokens.refreshToken(), REFRESH_TOKEN_PATH, jwtProperties.refreshTokenTtl());
    }

    public void addAccessToken(HttpServletResponse response, String token, Duration ttl) {
        addCookie(response, ACCESS_TOKEN, token, "/", ttl);
    }

    public void addOtpPending(HttpServletResponse response, String token) {
        addCookie(response, OTP_PENDING, token, REFRESH_TOKEN_PATH, JwtProvider.OTP_PENDING_TTL);
    }

    public void clearOtpPending(HttpServletResponse response) {
        addCookie(response, OTP_PENDING, "", REFRESH_TOKEN_PATH, Duration.ZERO);
    }

    public void clear(HttpServletResponse response) {
        addCookie(response, ACCESS_TOKEN, "", "/", Duration.ZERO);
        addCookie(response, REFRESH_TOKEN, "", REFRESH_TOKEN_PATH, Duration.ZERO);
    }

    /** HttpOnly·Secure(설정값)·SameSite=Lax 쿠키를 내려준다. 간편 로그인 인가 요청 쿠키도 이 메서드를 재사용한다. */
    public void addCookie(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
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
