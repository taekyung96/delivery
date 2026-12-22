package com.delivery.order.vo;

import com.delivery.order.entity.OrderItemEntity;

import java.util.List;

/**
 * 주문 메뉴 1줄.
 */
public record OrderItemResponseVo(String menuName, int quantity, long lineAmount, List<Option> options) {

    /** extraAmount는 메뉴 1개 기준. */
    public record Option(String optionGroupName, String optionName, long extraAmount) {
    }

    public static OrderItemResponseVo from(OrderItemEntity item) {
        return new OrderItemResponseVo(item.getMenuName(), item.getQuantity(), item.getLineAmount(),
                item.getOptions().stream()
                        .map(option -> new Option(option.getOptionGroupName(), option.getOptionName(),
                                option.getExtraAmount()))
                        .toList());
    }
}
