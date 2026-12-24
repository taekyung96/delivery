package com.delivery.review.repository;

import com.delivery.review.entity.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 리뷰 저장·조회. 지운 리뷰는 찾지 않는다.
 */
public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

    Optional<ReviewEntity> findByReviewIdAndUserIdAndUseTrue(Long reviewId, Long userId);

    long countByUserIdAndUseTrue(Long userId);
}
