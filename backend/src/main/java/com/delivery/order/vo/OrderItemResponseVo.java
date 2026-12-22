package com.delivery.order.vo;

import com.delivery.order.entity.OrderItemEntity;

/**
 * 주문 메뉴 1줄.
 */
public record OrderItemResponseVo(String menuName, int quantity, long lineAmount) {

    public static OrderItemResponseVo from(OrderItemEntity item) {
        return new OrderItemResponseVo(item.getMenuName(), item.getQuantity(), item.getLineAmount());
    }
}
