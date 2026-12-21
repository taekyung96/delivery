package com.delivery.user.vo;

import com.delivery.user.entity.UserRole;
import com.delivery.user.entity.UserStatus;

/**
 * 로그인 검증용 회원 정보. auth 도메인에만 넘기고 API 응답으로 내보내지 않는다.
 *
 * @param userEmail       복호화된 이메일 — 비밀번호 변경 시 이메일 아이디 포함 금지 검사(A4)에 쓴다
 * @param encodedPassword BCrypt 해시
 */
public record UserCredentialVo(Long userId, String userEmail, String encodedPassword, UserRole userRole,
                                UserStatus userStatus) {
}
