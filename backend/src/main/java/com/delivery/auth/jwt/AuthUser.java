package com.delivery.auth.jwt;

import com.delivery.user.entity.UserRole;

/**
 * 인증된 요청의 회원. 컨트롤러에서 {@code @AuthenticationPrincipal AuthUser}로 받는다.
 */
public record AuthUser(Long userId, UserRole userRole) {
}
