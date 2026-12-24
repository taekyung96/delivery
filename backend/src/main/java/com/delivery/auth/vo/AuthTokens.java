package com.delivery.auth.vo;

import com.delivery.user.vo.UserSummaryVo;

import java.time.Duration;

/**
 * 로그인·재발급 결과. 토큰은 쿠키로만 내려주고 응답 본문에 넣지 않는다.
 *
 * @param refreshToken 원문 (DB에는 해시만 저장)
 * @param accessTokenTtl Access 토큰이 만료되기까지의 시간 (쿠키 수명에 쓴다)
 * @param user         passwordChangeReason은 이 세션을 막아야 할 때만 값이 있다
 */
public record AuthTokens(String accessToken, String refreshToken, Duration accessTokenTtl, UserSummaryVo user) {
}
