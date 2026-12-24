package com.delivery.auth.vo;

import java.util.List;

/**
 * 인증 앱 연결 완료 응답. 복구 코드는 이 응답에서 한 번만 내려간다.
 *
 * @param user 로그인 중에 연결했으면 로그인한 회원, 로그인한 상태에서 연결했으면 null
 */
public record AuthOtpConfirmResponseVo(List<String> recoveryCodes, AuthUserResponseVo user) {

    @Override
    public String toString() {
        return "AuthOtpConfirmResponseVo[****]";
    }
}
