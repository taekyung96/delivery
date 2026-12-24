package com.delivery.adminrole.vo;

import com.delivery.adminrole.security.AdminMenu;

import java.util.List;
import java.util.Set;

/** 내가 볼 수 있는 권한 목록과 권한 편집에 쓰는 메뉴 목록. */
public record AdminRoleListResponseVo(List<Role> roles, List<MenuGroup> menuGroups, List<Integer> levels) {

    public record Role(Long roleId, String roleName, int level, boolean master, long userCount,
            Set<AdminMenu> menuCodes, boolean editable, boolean assignable) {
    }

    public record MenuGroup(String groupName, List<Menu> menus) {
    }

    public record Menu(AdminMenu menuCode, String menuName, String description, boolean masterOnly,
            boolean grantable) {
    }
}
