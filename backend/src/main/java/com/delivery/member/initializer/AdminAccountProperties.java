package com.delivery.member.initializer;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 운영자 계정 자동 생성 설정 (환경 변수 ADMIN_EMAIL, ADMIN_PASSWORD).
 */
@ConfigurationProperties(prefix = "admin")
public record AdminAccountProperties(String email, String password) {

    public boolean isConfigured() {
        return email != null && !email.isBlank() && password != null && !password.isBlank();
    }
}
