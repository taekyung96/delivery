package com.delivery.auth.vo;

import java.util.List;

/**
 * 인증 앱 연결 결과.
 *
 * @param tokens 로그인 중에 연결했으면 로그인 토큰, 로그인한 상태에서 연결했으면 null
 */
public record AuthOtpConfirmResult(List<String> recoveryCodes, AuthTokens tokens) {

    @Override
    public String toString() {
        return "AuthOtpConfirmResult[****]";
    }
}
