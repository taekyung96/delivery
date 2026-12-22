package com.delivery.menu.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 메뉴 순서 저장 요청. 가게의 메뉴 전체를 카테고리 묶음별로 담는다.
 */
public record MenuOrderRequestVo(@NotNull List<@NotNull @Valid Group> groups) {

    /** menuCategoryId가 null이면 "분류 없음". */
    public record Group(Long menuCategoryId, @NotNull List<@NotNull Long> menuIds) {
    }
}
