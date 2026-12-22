package com.delivery.user.vo;

import java.util.List;

/**
 * 사장님 상세 화면에 보여줄 가게 요약. 가게가 없으면 이 값 자체가 null이다.
 */
public record OwnerStoreSummaryVo(
        String storeName,
        List<String> categoryCodes,
        boolean open,
        long minOrderAmount,
        long deliveryFee) {
}
