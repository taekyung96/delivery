package com.delivery.menu.vo;

import java.util.List;

/**
 * 손님이 보는 가게 메뉴판. 카테고리와 메뉴 모두 화면 순서다.
 */
public record MenuBoardResponseVo(List<MenuCategoryResponseVo> categories, List<MenuItemResponseVo> menus) {
}
