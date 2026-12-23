package com.delivery.order.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 장바구니 금액 미리보기 요청.
 */
public record OrderQuoteRequestVo(
        @NotNull Long storeId,
        @NotNull @Size(max = 50) List<@NotNull @Valid OrderCartItemRequestVo> items) {
}
