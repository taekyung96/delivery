package com.delivery.menu.vo;

import com.delivery.menu.entity.MenuOptionGroupEntity;

import java.util.List;

/**
 * 메뉴 옵션 그룹 응답.
 */
public record MenuOptionGroupResponseVo(
        Long menuOptionGroupId,
        String optionGroupName,
        boolean required,
        int maxSelectCount,
        List<MenuOptionResponseVo> options) {

    public static MenuOptionGroupResponseVo from(MenuOptionGroupEntity group) {
        return new MenuOptionGroupResponseVo(group.getMenuOptionGroupId(), group.getOptionGroupName(),
                group.isRequired(), group.getMaxSelectCount(),
                group.getOptions().stream().map(MenuOptionResponseVo::from).toList());
    }
}
