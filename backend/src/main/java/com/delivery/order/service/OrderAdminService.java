package com.delivery.order.service;

import com.delivery.global.response.PageResponseVo;
import com.delivery.order.vo.OrderAdminCountsVo;
import com.delivery.order.vo.OrderAdminDetailResponseVo;
import com.delivery.order.vo.OrderAdminListItemResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;

import java.util.List;

/**
 * 운영자 주문 조회. 모든 가게의 주문을 읽기만 한다.
 */
public interface OrderAdminService {

    /**
     * @param status PAID | COOKING | COMPLETED | CLOSED(취소·실패), 전체면 null
     * @param q      주문번호 또는 가게 이름 부분 검색
     * @param days   1·7·30·90, 전체 기간이면 null
     */
    PageResponseVo<OrderAdminListItemResponseVo, OrderAdminCountsVo> listOrders(String status, String q, Integer days,
            int page);

    /** 주문 상세. 없으면 ORDER_NOT_FOUND. */
    OrderAdminDetailResponseVo getOrder(Long orderId);

    /** 가게의 최근 주문. */
    List<OrderListItemResponseVo> findRecentOrders(Long storeId, int limit);
}
