package com.delivery.review.vo;

/**
 * 리뷰를 쓸 주문과 가게 (ReviewMapper).
 */
public record ReviewTargetRowVo(Long orderId, Long storeId) {
}
