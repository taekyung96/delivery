package com.delivery.order.vo;

import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;

import java.time.OffsetDateTime;

/** 운영자 주문 목록·사장님 지난 주문의 1건. */
public record OrderListItemResponseVo(Long orderId, String orderNo, String storeName, String itemSummary,
        long totalAmount, OrderStatus status, String statusLabel, boolean testOrder, OffsetDateTime orderedAt) {

    public static OrderListItemResponseVo from(OrderListRowVo row) {
        return new OrderListItemResponseVo(row.orderId(), row.orderNo(), row.storeName(),
                OrderMenuSummary.of(row.firstMenuName(), row.firstQuantity(), row.lineCount()), row.totalAmount(),
                row.orderStatus(), OrderEntity.statusLabel(row.orderStatus(), row.canceledBy()), row.testOrder(),
                row.orderedAt());
    }
}
