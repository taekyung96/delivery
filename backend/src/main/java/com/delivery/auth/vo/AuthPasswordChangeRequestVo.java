package com.delivery.auth.vo;

import jakarta.validation.constraints.NotBlank;

/**
 * 로그인한 회원의 비밀번호 변경 요청.
 */
public record AuthPasswordChangeRequestVo(@NotBlank String currentPassword, @NotBlank String newPassword) {
}
