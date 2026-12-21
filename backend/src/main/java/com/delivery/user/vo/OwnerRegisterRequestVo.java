package com.delivery.user.vo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 운영자의 사장님 계정 등록 요청. 비밀번호는 받지 않는다 — 설정 링크를 메일로 보내 사장님이 직접 정한다 (D4).
 */
public record OwnerRegisterRequestVo(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(max = 50) String userName) {
}
