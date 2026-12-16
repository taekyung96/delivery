package com.delivery.member.vo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 운영자의 사장님 계정 등록 요청.
 *
 * @param password 초기 비밀번호 (8~64자)
 */
public record OwnerRegisterRequestVo(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(max = 50) String nickname) {
}
