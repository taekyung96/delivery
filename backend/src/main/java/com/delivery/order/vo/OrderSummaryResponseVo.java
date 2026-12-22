package com.delivery.order.vo;

import com.delivery.global.util.MaskingUtils;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;

import java.time.OffsetDateTime;
import java.util.stream.Collectors;

/**
 * 주문 카드 1건. 주소는 진행 중(PAID·COOKING)이면 전체, 끝난 주문이면 가려서 담는다.
 */
public record OrderSummaryResponseVo(
        Long orderId,
        String orderNo,
        OrderStatus status,
        String statusLabel,
        String itemSummary,
        long totalAmount,
        String address,
        String requestMemo,
        OffsetDateTime paidAt,
        OffsetDateTime acceptedAt,
        OffsetDateTime finishedAt,
        Integer expectedCookMinutes) {

    public static OrderSummaryResponseVo from(OrderEntity order) {
        String address = order.getDeliveryAddressDetail() == null
                ? order.getDeliveryAddress()
                : order.getDeliveryAddress() + " · " + order.getDeliveryAddressDetail();
        String itemSummary = order.getItems().stream()
                .map(item -> item.getMenuName() + " " + item.getQuantity() + "개")
                .collect(Collectors.joining(", "));
        return new OrderSummaryResponseVo(order.getOrderId(), order.getOrderNo(), order.getOrderStatus(),
                order.getStatusLabel(), itemSummary, order.getTotalAmount(),
                order.isInProgress() ? address : MaskingUtils.maskAddress(address), order.getRequestMemo(),
                order.getPaidAt(), order.getAcceptedAt(), order.getFinishedAt(), order.getExpectedCookMinutes());
    }
}
