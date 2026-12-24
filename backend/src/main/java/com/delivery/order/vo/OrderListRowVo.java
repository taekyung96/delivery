package com.delivery.order.vo;

import com.delivery.order.entity.CanceledBy;
import com.delivery.order.entity.OrderStatus;

import java.time.OffsetDateTime;

/** 주문 목록 조회 1행 (OrderMapper). orderedAt은 접수 일시, 결제 전이면 생성 일시다. */
public record OrderListRowVo(Long orderId, String orderNo, String storeName, String firstMenuName,
        int firstQuantity, int lineCount, long totalAmount, OrderStatus orderStatus, CanceledBy canceledBy,
        boolean testOrder, OffsetDateTime orderedAt, Long storeImageGroupId, String paymentStatus,
        boolean refundFailed) {
}
