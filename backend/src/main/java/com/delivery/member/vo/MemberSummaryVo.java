package com.delivery.member.vo;

import com.delivery.member.entity.MemberRole;

/**
 * 다른 도메인에 넘기는 회원 요약 정보.
 */
public record MemberSummaryVo(Long memberId, String nickname, MemberRole role) {
}
