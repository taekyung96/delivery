package com.delivery.adminrole.vo;

import com.delivery.adminrole.security.AdminMenu;

import java.util.List;
import java.util.Map;

/** 왼쪽 메뉴. groups는 내가 쓸 수 있는 것만이고, menuNames는 권한 없음 화면의 제목에 쓰는 전체 이름이다. */
public record AdminMyMenuResponseVo(String roleName, boolean master, List<Group> groups,
        Map<AdminMenu, String> menuNames) {

    public record Group(String groupName, List<Item> menus) {
    }

    public record Item(AdminMenu menuCode, String menuName) {
    }
}
