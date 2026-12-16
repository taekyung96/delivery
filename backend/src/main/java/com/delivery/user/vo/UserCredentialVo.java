package com.delivery.user.vo;

import com.delivery.user.entity.UserRole;

/**
 * 로그인 검증용 회원 정보. auth 도메인에만 넘기고 API 응답으로 내보내지 않는다.
 *
 * @param encodedPassword BCrypt 해시
 */
public record UserCredentialVo(Long userId, String encodedPassword, UserRole userRole) {
}
