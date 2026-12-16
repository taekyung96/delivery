package com.delivery.auth.jwt;

import com.delivery.user.entity.UserRole;

import java.time.Instant;

/**
 * 인증된 요청의 회원. 컨트롤러에서 {@code @AuthenticationPrincipal AuthUser}로 받는다.
 *
 * @param passwordChangeRequired 토큰 발급 시점에 비밀번호 변경이 필요했는지 (D3, pwd_change 클레임)
 * @param issuedAt                토큰 발급 시각(iat) — Access 토큰 즉시 무효화 비교에 쓴다 (A2)
 */
public record AuthUser(Long userId, UserRole userRole, boolean passwordChangeRequired, Instant issuedAt) {
}
