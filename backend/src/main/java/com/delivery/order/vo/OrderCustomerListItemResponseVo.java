package com.delivery.order.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * 손님 주문 목록의 1건. 주문 항목은 같은 단계에 펼쳐서 내려간다.
 *
 * @param refundStatus  환불이 없으면 null
 * @param storeImageUrl 가게 사진이 없으면 null
 */
public record OrderCustomerListItemResponseVo(@JsonUnwrapped OrderListItemResponseVo order,
        RefundStatus refundStatus, String storeImageUrl) {
}
