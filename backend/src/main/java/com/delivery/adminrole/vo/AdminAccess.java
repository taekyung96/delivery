package com.delivery.adminrole.vo;

import com.delivery.adminrole.security.AdminMenu;

import java.util.Set;

/** 지금 DB 기준의 운영자 권한. menus는 숨긴 메뉴를 뺀 쓸 수 있는 메뉴다. */
public record AdminAccess(Long userId, Long roleId, String roleName, int level, boolean master,
        Set<AdminMenu> menus) {

    /** 인터셉터가 요청에 담아 두는 이름. */
    public static final String ATTRIBUTE = "adminAccess";

    public boolean canUse(AdminMenu menu) {
        return menus.contains(menu);
    }

    public AdminScope scope() {
        return new AdminScope(roleId, level, master);
    }
}
