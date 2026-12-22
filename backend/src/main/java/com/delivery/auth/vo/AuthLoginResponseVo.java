package com.delivery.auth.vo;

/**
 * 로그인·복구 코드 확인 응답. 2차 인증이 필요하면 user가 null이고, 로그인이 끝났으면 otpStep이 null이다.
 */
public record AuthLoginResponseVo(AuthUserResponseVo user, OtpStep otpStep) {
}
