package com.delivery.support;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.user.entity.UserRole;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.List;

/** 서비스를 직접 부르는 테스트에서 "로그인한 운영자의 요청"을 흉내 낸다. 작업 기록이 이 값을 읽는다. */
public final class AdminContext {

    public static final String CLIENT_IP = "203.0.113.7";

    private AdminContext() {
    }

    public static void login(Long adminUserId) {
        AuthUser admin = new AuthUser(adminUserId, UserRole.ADMIN, false, Instant.now());
        SecurityContextHolder.getContext()
                .setAuthentication(UsernamePasswordAuthenticationToken.authenticated(admin, null, List.of()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(CLIENT_IP);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    public static void clear() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }
}
