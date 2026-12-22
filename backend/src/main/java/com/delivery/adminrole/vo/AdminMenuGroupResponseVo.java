package com.delivery.adminrole.vo;

import com.delivery.adminrole.security.AdminMenu;

import java.util.List;

/** 메뉴 관리 화면의 묶음. */
public record AdminMenuGroupResponseVo(String groupCode, String groupName, List<Item> menus) {

    public record Item(AdminMenu menuCode, String menuName, boolean used, boolean hideable) {
    }
}
