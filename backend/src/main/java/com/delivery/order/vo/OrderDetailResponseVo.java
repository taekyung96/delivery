package com.delivery.order.vo;

import com.delivery.global.util.MaskingUtils;
import com.delivery.order.entity.CanceledBy;
import com.delivery.order.entity.OrderEntity;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.util.List;

/**
 * 주문 상세. 요약 항목은 같은 단계에 펼쳐서 내려간다. 연락처는 항상 가린다.
 */
public record OrderDetailResponseVo(
        @JsonUnwrapped OrderSummaryResponseVo summary,
        List<OrderItemResponseVo> items,
        long menuAmount,
        long deliveryFee,
        String phone,
        String cancelReasonLabel,
        CanceledBy canceledBy) {

    public static OrderDetailResponseVo of(OrderEntity order, String cancelReasonLabel) {
        return new OrderDetailResponseVo(OrderSummaryResponseVo.from(order),
                order.getItems().stream().map(OrderItemResponseVo::from).toList(), order.getMenuAmount(),
                order.getDeliveryFee(), MaskingUtils.maskPhone(order.getReceiverPhone()), cancelReasonLabel,
                order.getCanceledBy());
    }
}
