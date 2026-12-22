package com.delivery.auth.vo;

/**
 * 로그인 결과. 2차 인증이 필요하면 tokens가 null이고 임시 토큰만 있다.
 */
public record LoginResult(AuthTokens tokens, OtpStep otpStep, String otpPendingToken) {

    public static LoginResult completed(AuthTokens tokens) {
        return new LoginResult(tokens, null, null);
    }

    public static LoginResult otpRequired(OtpStep step, String otpPendingToken) {
        return new LoginResult(null, step, otpPendingToken);
    }

    /** 로그에 토큰이 찍히지 않게 가린다. */
    @Override
    public String toString() {
        return "LoginResult[otpStep=" + otpStep + "]";
    }
}
