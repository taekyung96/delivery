package com.delivery.member.vo;

import com.delivery.member.entity.MemberRole;

/**
 * 로그인 검증용 회원 정보. auth 도메인에만 넘기고 API 응답으로 내보내지 않는다.
 *
 * @param encodedPassword BCrypt 해시
 */
public record MemberCredentialVo(Long memberId, String encodedPassword, MemberRole role) {
}
