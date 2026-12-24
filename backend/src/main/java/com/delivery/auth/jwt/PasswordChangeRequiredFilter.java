package com.delivery.auth.jwt;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.util.Set;

/**
 * 비밀번호 변경이 필요한 회원(pwd_change 클레임)의 요청을 막는다 (D3). 비밀번호 변경·로그아웃·내 정보·CSRF·
 * 재발급·활동 알림 요청만 예외로 허용한다. JwtAuthenticationFilter와 같은 이유로 빈 등록 금지, SecurityConfig에서만 등록한다.
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    /** 변경 필수 상태에서도 허용하는 요청 — HTTP 메서드 + 경로. */
    private record AllowedRequest(String method, String path) {
    }

    private static final Set<AllowedRequest> ALLOWED = Set.of(
            new AllowedRequest("POST", "/api/auth/password"),
            new AllowedRequest("POST", "/api/auth/logout"),
            new AllowedRequest("GET", "/api/auth/me"),
            new AllowedRequest("GET", "/api/auth/csrf"),
            new AllowedRequest("POST", "/api/auth/refresh"),
            new AllowedRequest("POST", "/api/auth/activity"));

    private final HandlerExceptionResolver handlerExceptionResolver;

    public PasswordChangeRequiredFilter(HandlerExceptionResolver handlerExceptionResolver) {
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (principal instanceof AuthUser user && user.passwordChangeRequired() && !isAllowed(request)) {
            handlerExceptionResolver.resolveException(request, response, null,
                    new BusinessException(ErrorCode.PASSWORD_CHANGE_REQUIRED));
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isAllowed(HttpServletRequest request) {
        return ALLOWED.contains(new AllowedRequest(request.getMethod(), request.getRequestURI()));
    }
}
