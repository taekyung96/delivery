package com.delivery.review.vo;

import java.math.BigDecimal;

/**
 * 가게의 평균 별점과 리뷰 수.
 *
 * @param averageRating 소수 첫째 자리까지. 리뷰가 없으면 null
 */
public record StoreRatingVo(Long storeId, BigDecimal averageRating, long reviewCount) {

    public static StoreRatingVo none(Long storeId) {
        return new StoreRatingVo(storeId, null, 0);
    }
}
