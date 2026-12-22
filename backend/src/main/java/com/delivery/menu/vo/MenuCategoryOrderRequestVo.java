package com.delivery.menu.vo;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 카테고리 순서 저장 요청. 가게의 카테고리 전체를 원하는 순서로 담는다.
 */
public record MenuCategoryOrderRequestVo(@NotNull List<@NotNull Long> menuCategoryIds) {
}
