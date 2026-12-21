package com.delivery.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 화면(Next.js) 주소 설정. 비밀번호 설정 링크 등 메일에 담는 URL을 만들 때 쓴다 (프로파일별 app.frontend-base-url).
 */
@ConfigurationProperties(prefix = "app")
public record FrontendProperties(String frontendBaseUrl) {
}
