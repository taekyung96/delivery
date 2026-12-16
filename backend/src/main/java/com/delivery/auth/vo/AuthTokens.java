package com.delivery.auth.vo;

import com.delivery.member.vo.MemberSummaryVo;

/**
 * 로그인·재발급 결과. 토큰은 쿠키로만 내려주고 응답 본문에 넣지 않는다.
 *
 * @param refreshToken 원문 (DB에는 해시만 저장)
 */
public record AuthTokens(String accessToken, String refreshToken, MemberSummaryVo member) {
}
