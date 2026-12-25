package com.delivery.order.service;

import com.delivery.global.response.PageResponseVo;
import com.delivery.order.vo.OrderAdminCountsVo;
import com.delivery.order.vo.OrderAdminDetailResponseVo;
import com.delivery.order.vo.OrderAdminListItemResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;

import java.time.LocalDate;
import java.util.List;

/**
 * 운영자 주문 조회. 모든 가게의 주문을 읽기만 한다. 엑셀을 받으면 작업 기록이 남는다.
 */
public interface OrderAdminService {

    /**
     * @param status PAID | COOKING | COMPLETED | CLOSED(취소·실패), 전체면 null
     * @param q      주문번호 또는 가게 이름 부분 검색
     * @param from   한국 날짜. to와 함께 없으면 전체 기간
     * @param to     이 날짜까지(포함)
     */
    PageResponseVo<OrderAdminListItemResponseVo, OrderAdminCountsVo> listOrders(String status, String q,
            LocalDate from, LocalDate to, int page);

    /** listOrders와 같은 조건의 모든 주문 엑셀. 작업 기록을 남긴다. 10,000건을 넘으면 INVALID_INPUT. */
    byte[] downloadOrders(String status, String q, LocalDate from, LocalDate to);

    /** 주문 상세. 없으면 ORDER_NOT_FOUND. */
    OrderAdminDetailResponseVo getOrder(Long orderId);

    /** 가게의 최근 주문. */
    List<OrderListItemResponseVo> findRecentOrders(Long storeId, int limit);
}
