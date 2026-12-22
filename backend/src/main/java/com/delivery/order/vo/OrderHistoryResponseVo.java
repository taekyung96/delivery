package com.delivery.order.vo;

import com.delivery.global.response.PageResponseVo;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** 지난 주문 목록. 페이지 항목은 같은 단계에 펼쳐서 내려간다. */
public record OrderHistoryResponseVo(
        @JsonUnwrapped PageResponseVo<OrderListItemResponseVo, OrderHistoryCountsVo> page,
        OrderSalesVo sales) {
}
