package com.delivery.order.vo;

import com.delivery.global.util.MaskingUtils;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 운영자 주문 상세. 연락처와 주소(상세 주소 포함)는 주문 상태와 상관없이 항상 가린다.
 * 결제가 없는 주문은 paymentStatusLabel·paymentMethod·refundedAt이 null이다.
 */
public record OrderAdminDetailResponseVo(
        Long orderId,
        String orderNo,
        OrderStatus status,
        String statusLabel,
        boolean testOrder,
        Long storeId,
        String storeName,
        String customerName,
        String phone,
        String address,
        String requestMemo,
        List<OrderItemResponseVo> items,
        long deliveryFee,
        long totalAmount,
        String paymentStatusLabel,
        String paymentMethod,
        OffsetDateTime refundedAt,
        List<OrderProgressResponseVo> progress) {

    public static OrderAdminDetailResponseVo of(OrderEntity order, String storeName, String customerName,
            String cancelReasonLabel, OrderPaymentRowVo payment) {
        String address = order.getDeliveryAddressDetail() == null
                ? order.getDeliveryAddress()
                : order.getDeliveryAddress() + " · " + order.getDeliveryAddressDetail();
        return new OrderAdminDetailResponseVo(order.getOrderId(), order.getOrderNo(), order.getOrderStatus(),
                order.getStatusLabel(), order.isTestOrder(), order.getStoreId(), storeName, customerName,
                MaskingUtils.maskPhone(order.getReceiverPhone()), MaskingUtils.maskAddress(address),
                order.getRequestMemo(), order.getItems().stream().map(OrderItemResponseVo::from).toList(),
                order.getDeliveryFee(), order.getTotalAmount(),
                payment == null ? null : payment.statusLabel(), payment == null ? null : payment.paymentMethod(),
                payment == null ? null : payment.canceledAt(),
                OrderProgressResponseVo.listOf(order, cancelReasonLabel));
    }
}
