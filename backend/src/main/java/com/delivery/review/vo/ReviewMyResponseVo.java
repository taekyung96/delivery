package com.delivery.review.vo;

import java.time.OffsetDateTime;

/**
 * 내가 쓴 리뷰 응답.
 */
public record ReviewMyResponseVo(Long reviewId, Long storeId, String storeName, String storeImageUrl,
        String itemSummary, OffsetDateTime orderedAt, int rating, String content, OffsetDateTime writtenAt) {
}
