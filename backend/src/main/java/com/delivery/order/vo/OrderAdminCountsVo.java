package com.delivery.order.vo;

/** 운영자 주문 필터별 건수. closed는 취소·실패다. all에는 결제 대기도 들어간다. refundFailed는 기간과 상관없이 센다. */
public record OrderAdminCountsVo(long all, long paid, long cooking, long completed, long closed,
        long refundFailed) {
}
