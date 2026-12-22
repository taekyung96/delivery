package com.delivery.menu.vo;

import com.delivery.menu.entity.MenuCategoryEntity;

/**
 * 메뉴 카테고리 응답.
 */
public record MenuCategoryResponseVo(Long menuCategoryId, String menuCategoryName) {

    public static MenuCategoryResponseVo of(MenuCategoryEntity category) {
        return new MenuCategoryResponseVo(category.getMenuCategoryId(), category.getMenuCategoryName());
    }
}
