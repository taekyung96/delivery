package com.delivery.store.vo;

import com.delivery.review.vo.StoreRatingVo;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.math.BigDecimal;

/**
 * 손님이 보는 가게. 가게 항목은 같은 단계에 펼쳐서 내려간다.
 *
 * @param averageRating 소수 첫째 자리까지. 리뷰가 없으면 null
 */
public record StoreCustomerResponseVo(@JsonUnwrapped StoreDetailResponseVo store, BigDecimal averageRating,
        long reviewCount) {

    public static StoreCustomerResponseVo of(StoreDetailResponseVo store, StoreRatingVo rating) {
        return new StoreCustomerResponseVo(store, rating.averageRating(), rating.reviewCount());
    }
}
