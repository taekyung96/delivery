package com.delivery.menu.vo;

import com.delivery.menu.entity.MenuOptionEntity;

/**
 * 메뉴 옵션 선택지 응답.
 */
public record MenuOptionResponseVo(Long menuOptionId, String optionName, long extraAmount, boolean soldOut) {

    public static MenuOptionResponseVo from(MenuOptionEntity option) {
        return new MenuOptionResponseVo(option.getMenuOptionId(), option.getOptionName(), option.getExtraAmount(),
                option.isSoldOut());
    }
}
