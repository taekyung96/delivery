package com.delivery.auth.vo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * 이메일 로그인 요청 (사장님·운영자).
 */
public record AuthLoginRequestVo(@NotBlank @Email String email, @NotBlank String password) {
}
