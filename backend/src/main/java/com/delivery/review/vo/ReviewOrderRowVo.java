package com.delivery.review.vo;

import java.time.OffsetDateTime;

/**
 * 리뷰를 쓸 수 있는 주문 1행 (ReviewMapper).
 */
public record ReviewOrderRowVo(String orderNo, Long storeId, String storeName, Long storeImageGroupId,
        String firstMenuName, int firstQuantity, int lineCount, OffsetDateTime orderedAt) {
}
