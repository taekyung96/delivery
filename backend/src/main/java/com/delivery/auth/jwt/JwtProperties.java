package com.delivery.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * JWT 설정. secret은 환경 변수 JWT_SECRET(base64, 32바이트 이상).
 */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {

    /** 로그·오류 보고에 서명 키가 찍히지 않게 가린다. */
    @Override
    public String toString() {
        return "JwtProperties[secret=****, accessTokenTtl=" + accessTokenTtl + ", refreshTokenTtl=" + refreshTokenTtl + "]";
    }
}
