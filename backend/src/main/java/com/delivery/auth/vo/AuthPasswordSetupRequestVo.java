package com.delivery.auth.vo;

import jakarta.validation.constraints.NotBlank;

/** 비밀번호 설정 요청. */
public record AuthPasswordSetupRequestVo(@NotBlank String token, @NotBlank String newPassword) {
}
