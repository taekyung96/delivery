package com.delivery.review.service;

import com.delivery.global.response.PageResponseVo;
import com.delivery.review.vo.ReviewChangeRequestVo;
import com.delivery.review.vo.ReviewMyResponseVo;
import com.delivery.review.vo.ReviewOrderResponseVo;
import com.delivery.review.vo.ReviewSaveResponseVo;
import com.delivery.review.vo.ReviewStoreResponseVo;
import com.delivery.review.vo.ReviewStoreSummaryVo;
import com.delivery.review.vo.ReviewWriteRequestVo;
import com.delivery.review.vo.StoreRatingVo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 손님 리뷰. 남의 리뷰와 지운 리뷰는 REVIEW_NOT_FOUND.
 */
public interface ReviewService {

    /** 조리 완료 뒤 7일 안이고 아직 리뷰를 쓰지 않은 내 주문. */
    List<ReviewOrderResponseVo> findWritableOrders(Long userId);

    PageResponseVo<ReviewMyResponseVo, Void> findMyReviews(Long userId, int page);

    ReviewMyResponseVo findMyReview(Long userId, Long reviewId);

    /** 쓸 수 없는 주문이거나 이미 쓴 주문이면 REVIEW_NOT_WRITABLE. */
    ReviewSaveResponseVo write(Long userId, ReviewWriteRequestVo request);

    void change(Long userId, Long reviewId, ReviewChangeRequestVo request);

    /** 지운 주문에는 다시 쓸 수 없다. */
    void delete(Long userId, Long reviewId);

    long countMyReviews(Long userId);

    PageResponseVo<ReviewStoreResponseVo, ReviewStoreSummaryVo> findStoreReviews(Long storeId, int page);

    /** 가게 ID → 평균 별점. 리뷰가 없는 가게는 들어 있지 않다. */
    Map<Long, StoreRatingVo> findRatings(Collection<Long> storeIds);

    /** 보관 기간이 지난 주문의 리뷰를 지운다. */
    void deleteByOrderIds(List<Long> orderIds);
}
