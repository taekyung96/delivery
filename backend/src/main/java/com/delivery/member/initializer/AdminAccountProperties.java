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

    /** 로그·예외 메시지에 이메일·비밀번호 원문이 찍히지 않도록 마스킹한다. */
    @Override
    public String toString() {
        return "AdminAccountProperties[email=****, password=****]";
    }
}
