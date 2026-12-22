package com.delivery.menu.vo;

import com.delivery.menu.entity.MenuEntity;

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
        String imageUrl) {

    private static final String FILE_URL_PREFIX = "/api/files/";

    public static MenuItemResponseVo of(MenuEntity menu, Long activeImageFileId) {
        String imageUrl = activeImageFileId == null ? null : FILE_URL_PREFIX + activeImageFileId;
        return new MenuItemResponseVo(menu.getMenuId(), menu.getMenuCategoryId(), menu.getMenuName(), menu.getMenuDescription(),
                menu.getMenuPrice(), menu.isSoldOut(), menu.isSignature(), imageUrl);
    }
}
