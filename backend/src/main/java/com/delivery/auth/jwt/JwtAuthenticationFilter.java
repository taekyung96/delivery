package com.delivery.auth.jwt;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserAuthStatusVo;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * 요청의 Access 토큰을 검증해 인증 정보를 넣는다. 토큰이 없거나 틀리면 인증 없이 넘기고,
 * 보호된 경로면 Security가 401을 돌려준다. SecurityConfig에서만 등록한다(빈으로 만들면 서블릿 필터로 한 번 더 등록된다).
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;
    private final UserService userService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        resolveToken(request).flatMap(jwtProvider::parse)
                .filter(this::isCredentialsStillValid)
                .ifPresent(user -> {
                    UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                            user, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.userRole().name())));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
        chain.doFilter(request, response);
    }

    /**
     * 비밀번호 변경·계정 정지 이후 발급된 옛 토큰을 거부하고, 더 이상 ACTIVE가 아니거나 없는 회원도 거부한다
     * (A1·A2). 요청마다 이메일 복호화 없는 가벼운 투영 조회를 한 번만 한다.
     */
    private boolean isCredentialsStillValid(AuthUser user) {
        return userService.findAuthStatus(user.userId())
                .filter(UserAuthStatusVo::active)
                .filter(status -> !isStale(user, status))
                .isPresent();
    }

    /** iat은 이미 초 단위(JWT NumericDate)라 credentials_changed_at만 초 단위로 맞춰 비교한다. */
    private boolean isStale(AuthUser user, UserAuthStatusVo status) {
        if (status.credentialsChangedAt() == null) {
            return false;
        }
        return user.issuedAt().isBefore(status.credentialsChangedAt().toInstant().truncatedTo(ChronoUnit.SECONDS));
    }

    /** 쿠키를 먼저 보고, 없으면 Authorization 헤더를 본다 (ADR 0006: 나중에 모바일 앱은 헤더 사용). */
    private Optional<String> resolveToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (AuthCookieManager.ACCESS_TOKEN.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                    return Optional.of(cookie.getValue());
                }
            }
        }
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            return Optional.of(header.substring(BEARER_PREFIX.length()));
        }
        return Optional.empty();
    }
}
