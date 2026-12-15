package com.delivery.auth.cookie;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 토큰 쿠키 설정. 로컬(http)만 secure=false.
 */
@ConfigurationProperties(prefix = "auth.cookie")
public record AuthCookieProperties(boolean secure) {
}
