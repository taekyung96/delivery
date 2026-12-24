package com.delivery.review.vo;

/**
 * 별점별 리뷰 수 1행 (ReviewMapper).
 */
public record ReviewRatingCountRowVo(int rating, long reviewCount) {
}
