package com.delivery.auth.vo;

/**
 * 인증 앱 연결 준비 응답. 비밀값이라 {@code @Idempotent}를 붙이지 않는다(응답 본문이 DB에 남는다).
 */
public record AuthOtpSetupResponseVo(String otpauthUri, String secretKey) {

    @Override
    public String toString() {
        return "AuthOtpSetupResponseVo[****]";
    }
}
