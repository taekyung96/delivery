package com.delivery.global.config;

import com.delivery.adminrole.security.AdminMenuInterceptor;
import com.delivery.global.idempotency.IdempotencyInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 설정. 운영자 메뉴 권한 인터셉터와 멱등 키 인터셉터를 API 경로에 건다 (ADR 0021) — 실제 검사는 `@Idempotent` API에서만 한다.
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final IdempotencyInterceptor idempotencyInterceptor;
    private final AdminMenuInterceptor adminMenuInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 권한 검사가 먼저다 — 권한이 없는 요청이 저장된 응답을 받아 가지 않게 한다
        registry.addInterceptor(adminMenuInterceptor).order(0);
        registry.addInterceptor(idempotencyInterceptor).addPathPatterns("/api/**").order(1);
    }
}
