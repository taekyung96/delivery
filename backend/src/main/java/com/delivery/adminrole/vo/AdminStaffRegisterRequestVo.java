package com.delivery.adminrole.vo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminStaffRegisterRequestVo(
        @NotBlank(message = "이름을 입력해 주세요") @Size(max = 50, message = "이름은 50자까지예요") String userName,
        @NotBlank(message = "이메일을 입력해 주세요") @Email(message = "이메일 형식이 아니에요") String email,
        @NotNull(message = "권한을 골라 주세요") Long roleId) {
}
