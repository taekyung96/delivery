package com.delivery.review.vo;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 가게 리뷰 요약.
 *
 * @param averageRating 리뷰가 없으면 null
 * @param ratingCounts  별점(1~5)별 리뷰 수. 없는 별점은 0
 */
public record ReviewStoreSummaryVo(BigDecimal averageRating, Map<Integer, Long> ratingCounts) {
}
