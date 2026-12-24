package com.delivery.review.mapper;

import com.delivery.review.vo.ReviewOrderRowVo;
import com.delivery.review.vo.ReviewRatingCountRowVo;
import com.delivery.review.vo.ReviewRowVo;
import com.delivery.review.vo.ReviewTargetRowVo;
import com.delivery.review.vo.StoreRatingVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 리뷰 조회. 조회 전용이고 지운 리뷰는 뺀다.
 */
@Mapper
public interface ReviewMapper {

    /** 리뷰를 쓸 수 있는 주문, 최근 완료순. since 이후에 조리 완료된 것만 찾는다. */
    List<ReviewOrderRowVo> findWritableOrders(@Param("userId") Long userId, @Param("since") OffsetDateTime since);

    /** 쓸 수 없는 주문이면 null. */
    ReviewTargetRowVo findWritableOrder(@Param("userId") Long userId, @Param("orderNo") String orderNo,
            @Param("since") OffsetDateTime since);

    /** 최근순. reviewId가 null이면 전체. */
    List<ReviewRowVo> findMyReviews(@Param("userId") Long userId, @Param("reviewId") Long reviewId,
            @Param("offset") long offset, @Param("limit") int limit);

    /** 최근순. */
    List<ReviewRowVo> findStoreReviews(@Param("storeId") Long storeId, @Param("offset") long offset,
            @Param("limit") int limit);

    /** 리뷰가 있는 가게만 나온다. storeIds는 비어 있으면 안 된다. */
    List<StoreRatingVo> findRatings(@Param("storeIds") Collection<Long> storeIds);

    List<ReviewRatingCountRowVo> countByRating(@Param("storeId") Long storeId);
}
