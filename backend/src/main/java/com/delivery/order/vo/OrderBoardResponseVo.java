package com.delivery.order.vo;

import java.util.List;

/**
 * 주문 접수 보드.
 *
 * @param defaultCookMinutes 수락 대화상자의 기본 조리 시간 — 가장 최근에 수락한 주문의 값
 * @param hasAnyOrder        가게에 주문이 한 건이라도 있었는지 — 첫 사용 안내 표시 조건
 */
public record OrderBoardResponseVo(
        List<OrderSummaryResponseVo> newOrders,
        List<OrderSummaryResponseVo> cookingOrders,
        List<OrderSummaryResponseVo> doneOrders,
        int defaultCookMinutes,
        boolean hasAnyOrder) {
}
