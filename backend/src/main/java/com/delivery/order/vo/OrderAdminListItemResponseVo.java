package com.delivery.order.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * 운영자 주문 목록의 1건. 주문 항목은 같은 단계에 펼쳐서 내려간다.
 *
 * @param refundFailed 환불에 실패해 다시 시도하는 중인지 여부
 */
public record OrderAdminListItemResponseVo(@JsonUnwrapped OrderListItemResponseVo order, boolean refundFailed) {
}
