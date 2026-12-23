package com.delivery.order.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 장바구니 1줄. 이름과 금액은 받지 않는다 — 서버가 지금 메뉴로 계산한다.
 */
public record OrderCartItemRequestVo(
        @NotNull Long menuId,
        @NotNull @Size(max = 100) List<@NotNull Long> menuOptionIds,
        @Min(1) @Max(99) int quantity) {
}
