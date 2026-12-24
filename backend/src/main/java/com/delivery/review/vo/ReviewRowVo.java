package com.delivery.review.vo;

import java.time.OffsetDateTime;

/**
 * 리뷰 1행 (ReviewMapper).
 */
public record ReviewRowVo(String orderNo, Long storeId, String storeName, Long storeImageGroupId,
        String firstMenuName, int firstQuantity, int lineCount, OffsetDateTime orderedAt, Long reviewId,
        String userName, boolean withdrawn, int rating, String content, OffsetDateTime writtenAt) {
}
