package com.delivery.support;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.user.entity.UserRole;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.time.Instant;
import java.util.List;

/** 웹 슬라이스 테스트의 로그인한 운영자(회원 번호 1). 메뉴 인터셉터가 {@link AuthUser}를 읽는다. */
@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithAdmin.Factory.class)
public @interface WithAdmin {

    class Factory implements WithSecurityContextFactory<WithAdmin> {

        @Override
        public SecurityContext createSecurityContext(WithAdmin annotation) {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    new AuthUser(1L, UserRole.ADMIN, false, Instant.now()), null,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
            return context;
        }
    }
}
