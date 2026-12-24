package com.delivery.review.repository;

import com.delivery.review.entity.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 리뷰 저장·조회. 지운 리뷰는 찾지 않는다.
 */
public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

    Optional<ReviewEntity> findByReviewIdAndUserIdAndUseTrue(Long reviewId, Long userId);

    long countByUserIdAndUseTrue(Long userId);

    @Modifying
    @Query("delete from ReviewEntity r where r.orderId in :orderIds")
    void deleteByOrderIds(@Param("orderIds") List<Long> orderIds);
}
