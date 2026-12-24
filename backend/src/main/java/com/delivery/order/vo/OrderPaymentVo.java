package com.delivery.order.vo;

import com.delivery.order.entity.CanceledBy;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;

/**
 * 결제 처리에 필요한 주문 값. 다른 도메인에 Entity 대신 건넨다.
 */
public record OrderPaymentVo(Long orderId, String orderNo, String storeName, String itemSummary, long totalAmount,
        OrderStatus status, CanceledBy canceledBy) {

    public static OrderPaymentVo of(OrderEntity order, String storeName) {
        String summary = order.getItems().isEmpty()
                ? OrderMenuSummary.of(null, 0, 0)
                : OrderMenuSummary.of(order.getItems().getFirst().getMenuName(),
                        order.getItems().getFirst().getQuantity(), order.getItems().size());
        return new OrderPaymentVo(order.getOrderId(), order.getOrderNo(), storeName, summary,
                order.getTotalAmount(), order.getOrderStatus(), order.getCanceledBy());
    }

    public boolean isPending() {
        return status == OrderStatus.PAYMENT_PENDING;
    }
}
