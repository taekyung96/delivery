package com.delivery.menu.vo;

import com.delivery.menu.entity.MenuEntity;

import java.util.List;

/**
 * 메뉴 응답. {@code imageUrl}은 {@code GET /api/files/{id}} 경로 또는 사진이 없으면 null.
 */
public record MenuItemResponseVo(
        Long menuId,
        Long menuCategoryId,
        String menuName,
        String menuDescription,
        long menuPrice,
        boolean soldOut,
        boolean signature,
        String imageUrl,
        List<MenuOptionGroupResponseVo> optionGroups) {

    private static final String FILE_URL_PREFIX = "/api/files/";

    public static MenuItemResponseVo of(MenuEntity menu, Long activeImageFileId,
            List<MenuOptionGroupResponseVo> optionGroups) {
        String imageUrl = activeImageFileId == null ? null : FILE_URL_PREFIX + activeImageFileId;
        return new MenuItemResponseVo(menu.getMenuId(), menu.getMenuCategoryId(), menu.getMenuName(), menu.getMenuDescription(),
                menu.getMenuPrice(), menu.isSoldOut(), menu.isSignature(), imageUrl, optionGroups);
    }
}
