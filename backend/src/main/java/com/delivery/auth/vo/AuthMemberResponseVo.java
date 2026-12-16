package com.delivery.auth.vo;

import com.delivery.member.entity.MemberRole;
import com.delivery.member.vo.MemberSummaryVo;

/**
 * 로그인한 회원 정보 응답 (로그인·재발급·내 정보).
 */
public record AuthMemberResponseVo(Long memberId, String nickname, MemberRole role) {

    public static AuthMemberResponseVo from(MemberSummaryVo member) {
        return new AuthMemberResponseVo(member.memberId(), member.nickname(), member.role());
    }
}
