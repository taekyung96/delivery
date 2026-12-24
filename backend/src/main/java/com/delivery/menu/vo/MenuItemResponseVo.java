package com.delivery.menu.vo;

import com.delivery.global.util.FileUrls;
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

    public static MenuItemResponseVo of(MenuEntity menu, Long activeImageFileId,
            List<MenuOptionGroupResponseVo> optionGroups) {
        String imageUrl = FileUrls.of(activeImageFileId);
        return new MenuItemResponseVo(menu.getMenuId(), menu.getMenuCategoryId(), menu.getMenuName(), menu.getMenuDescription(),
                menu.getMenuPrice(), menu.isSoldOut(), menu.isSignature(), imageUrl, optionGroups);
    }

    /** 고를 수 있는 선택지가 없는 필수 그룹이 있으면 품절로 바꾼다. */
    public MenuItemResponseVo forCustomer() {
        boolean blocked = optionGroups.stream()
                .anyMatch(group -> group.required()
                        && group.options().stream().allMatch(MenuOptionResponseVo::soldOut));
        return new MenuItemResponseVo(menuId, menuCategoryId, menuName, menuDescription, menuPrice,
                soldOut || blocked, signature, imageUrl, optionGroups);
    }
}
