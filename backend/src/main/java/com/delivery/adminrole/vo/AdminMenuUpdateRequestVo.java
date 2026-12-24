package com.delivery.adminrole.vo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 보내지 않은 항목은 그대로 둔다. */
public record AdminMenuUpdateRequestVo(
        @Pattern(regexp = "(?s).*\\S.*", message = "이름을 입력해 주세요") @Size(max = 20, message = "이름은 20자까지예요")
        String menuName,
        Boolean used) {
}
