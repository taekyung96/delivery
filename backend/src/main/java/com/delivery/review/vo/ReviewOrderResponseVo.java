package com.delivery.review.vo;

import java.time.OffsetDateTime;

/**
 * 리뷰를 쓸 수 있는 주문 응답.
 */
public record ReviewOrderResponseVo(String orderNo, Long storeId, String storeName, String storeImageUrl,
        String itemSummary, OffsetDateTime orderedAt) {
}
