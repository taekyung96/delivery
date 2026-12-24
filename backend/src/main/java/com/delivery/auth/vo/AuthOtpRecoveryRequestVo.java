package com.delivery.auth.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 복구 코드 확인 요청. */
public record AuthOtpRecoveryRequestVo(@NotBlank @Size(max = 30) String recoveryCode) {

    @Override
    public String toString() {
        return "AuthOtpRecoveryRequestVo[recoveryCode=****]";
    }
}
