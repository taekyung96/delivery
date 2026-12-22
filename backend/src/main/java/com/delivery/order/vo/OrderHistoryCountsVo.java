package com.delivery.order.vo;

/** 지난 주문 필터별 건수. closed는 거절·취소다. */
public record OrderHistoryCountsVo(long all, long completed, long closed) {
}
