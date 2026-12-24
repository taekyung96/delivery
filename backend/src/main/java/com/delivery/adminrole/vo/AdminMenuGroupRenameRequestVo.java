package com.delivery.adminrole.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminMenuGroupRenameRequestVo(
        @NotBlank(message = "이름을 입력해 주세요") @Size(max = 20, message = "이름은 20자까지예요") String groupName) {
}
