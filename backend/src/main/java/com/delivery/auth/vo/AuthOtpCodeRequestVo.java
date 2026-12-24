package com.delivery.auth.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** 인증 앱 코드 확인 요청. */
public record AuthOtpCodeRequestVo(@NotBlank @Pattern(regexp = "\\d{6}") String code) {

    @Override
    public String toString() {
        return "AuthOtpCodeRequestVo[code=****]";
    }
}
