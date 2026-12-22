package com.delivery.store.vo;

import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.time.OffsetDateTime;
import java.util.List;

/** 운영자 가게 상세. 가게 항목은 같은 단계에 펼쳐서 내려간다. */
public record StoreAdminDetailResponseVo(@JsonUnwrapped StoreDetailResponseVo store, Long ownerUserId,
        String ownerName, OffsetDateTime createdAt, List<MenuItemResponseVo> menus,
        List<OrderListItemResponseVo> recentOrders) {
}
