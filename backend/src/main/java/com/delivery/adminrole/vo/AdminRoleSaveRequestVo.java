package com.delivery.adminrole.vo;

import com.delivery.adminrole.security.AdminMenu;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AdminRoleSaveRequestVo(
        @NotBlank(message = "권한 이름을 입력해 주세요") @Size(max = 20, message = "권한 이름은 20자까지예요") String roleName,
        @Min(value = 2, message = "레벨은 2~5예요") @Max(value = 5, message = "레벨은 2~5예요") int level,
        @NotEmpty(message = "메뉴를 하나 이상 골라 주세요") Set<@NotNull AdminMenu> menuCodes) {
}
