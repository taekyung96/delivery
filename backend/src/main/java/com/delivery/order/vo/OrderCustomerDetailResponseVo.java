package com.delivery.order.vo;

import com.delivery.global.util.MaskingUtils;
import com.delivery.order.entity.CanceledBy;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 손님 주문 상세. 주소와 연락처는 가려서 담는다.
 */
public record OrderCustomerDetailResponseVo(
        String orderNo,
        Long storeId,
        String storeName,
        OrderStatus status,
        String statusLabel,
        CanceledBy canceledBy,
        String cancelReasonLabel,
        List<OrderItemResponseVo> items,
        long menuAmount,
        long deliveryFee,
        long totalAmount,
        String address,
        String phone,
        String requestMemo,
        Integer expectedCookMinutes,
        OffsetDateTime createdAt,
        OffsetDateTime paidAt,
        OffsetDateTime acceptedAt,
        OffsetDateTime finishedAt) {

    public static OrderCustomerDetailResponseVo of(OrderEntity order, String storeName, String cancelReasonLabel) {
        return new OrderCustomerDetailResponseVo(order.getOrderNo(), order.getStoreId(), storeName,
                order.getOrderStatus(), order.getStatusLabel(), order.getCanceledBy(), cancelReasonLabel,
                order.getItems().stream().map(OrderItemResponseVo::from).toList(), order.getMenuAmount(),
                order.getDeliveryFee(), order.getTotalAmount(), MaskingUtils.maskAddress(order.getDeliveryAddress()),
                MaskingUtils.maskPhone(order.getReceiverPhone()), order.getRequestMemo(),
                order.getExpectedCookMinutes(), order.getCreatedAt(), order.getPaidAt(), order.getAcceptedAt(),
                order.getFinishedAt());
    }
}
