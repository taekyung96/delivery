package com.delivery.menu.vo;

import jakarta.validation.constraints.NotNull;

/**
 * 메뉴 카테고리 추가·이름 바꾸기 요청. 앞뒤 공백을 지우고 1~20자인지 서비스에서 확인한다.
 */
public record MenuCategorySaveRequestVo(@NotNull String menuCategoryName) {
}
