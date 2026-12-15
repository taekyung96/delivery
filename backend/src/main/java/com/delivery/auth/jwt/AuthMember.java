package com.delivery.auth.jwt;

import com.delivery.member.entity.MemberRole;

/**
 * 인증된 요청의 회원. 컨트롤러에서 {@code @AuthenticationPrincipal AuthMember}로 받는다.
 */
public record AuthMember(Long memberId, MemberRole role) {
}
