package com.delivery.adminrole.vo;

public record AdminAccessRowVo(Long userId, Long roleId, String roleName, int roleLevel, boolean master,
        String menuCode) {
}
