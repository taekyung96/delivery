package com.delivery.adminrole.vo;

import jakarta.validation.constraints.NotNull;

public record AdminStaffRoleRequestVo(@NotNull(message = "권한을 골라 주세요") Long roleId) {
}
