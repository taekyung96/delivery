package com.delivery.review.service.impl;

import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.FileUrls;
import com.delivery.order.vo.OrderMenuSummary;
import com.delivery.review.entity.ReviewEntity;
import com.delivery.review.mapper.ReviewMapper;
import com.delivery.review.repository.ReviewRepository;
import com.delivery.review.service.ReviewService;
import com.delivery.review.vo.ReviewChangeRequestVo;
import com.delivery.review.vo.ReviewMyResponseVo;
import com.delivery.review.vo.ReviewOrderResponseVo;
import com.delivery.review.vo.ReviewOrderRowVo;
import com.delivery.review.vo.ReviewRatingCountRowVo;
import com.delivery.review.vo.ReviewRowVo;
import com.delivery.review.vo.ReviewSaveResponseVo;
import com.delivery.review.vo.ReviewStoreResponseVo;
import com.delivery.review.vo.ReviewStoreSummaryVo;
import com.delivery.review.vo.ReviewTargetRowVo;
import com.delivery.review.vo.ReviewWriteRequestVo;
import com.delivery.review.vo.StoreRatingVo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * 손님 리뷰 구현.
 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final int WRITABLE_DAYS = 7;
    private static final int MAX_RATING = 5;

    private final ReviewRepository reviewRepository;
    private final ReviewMapper reviewMapper;
    private final FileService fileService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<ReviewOrderResponseVo> findWritableOrders(Long userId) {
        List<ReviewOrderRowVo> rows = reviewMapper.findWritableOrders(userId, writableSince());
        Map<Long, Long> images = imageFileIds(rows.stream().map(ReviewOrderRowVo::storeImageGroupId));
        return rows.stream()
                .map(row -> new ReviewOrderResponseVo(row.orderNo(), row.storeId(), row.storeName(),
                        imageUrl(images, row.storeImageGroupId()),
                        OrderMenuSummary.of(row.firstMenuName(), row.firstQuantity(), row.lineCount()),
                        row.orderedAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<ReviewMyResponseVo, Void> findMyReviews(Long userId, int page) {
        int safePage = Math.max(page, 0);
        List<ReviewRowVo> rows = reviewMapper.findMyReviews(userId, null, offset(safePage), PageResponseVo.PAGE_SIZE);
        return PageResponseVo.of(toMyResponses(rows), safePage, countMyReviews(userId), null);
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewMyResponseVo findMyReview(Long userId, Long reviewId) {
        return toMyResponses(reviewMapper.findMyReviews(userId, reviewId, 0, 1)).stream().findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
    }

    @Override
    @Transactional
    public ReviewSaveResponseVo write(Long userId, ReviewWriteRequestVo request) {
        ReviewTargetRowVo target = reviewMapper.findWritableOrder(userId, request.orderNo(), writableSince());
        if (target == null) {
            throw new BusinessException(ErrorCode.REVIEW_NOT_WRITABLE);
        }
        try {
            return new ReviewSaveResponseVo(reviewRepository.saveAndFlush(ReviewEntity.create(target.orderId(),
                    target.storeId(), userId, request.rating(), request.content())).getReviewId());
        } catch (DataIntegrityViolationException e) {
            // 같은 주문에 동시에 쓰면 먼저 저장된 쪽만 남는다(order_id unique)
            throw new BusinessException(ErrorCode.REVIEW_NOT_WRITABLE);
        }
    }

    @Override
    @Transactional
    public void change(Long userId, Long reviewId, ReviewChangeRequestVo request) {
        requireReview(userId, reviewId).change(request.rating(), request.content());
    }

    @Override
    @Transactional
    public void delete(Long userId, Long reviewId) {
        requireReview(userId, reviewId).delete();
    }

    @Override
    @Transactional(readOnly = true)
    public long countMyReviews(Long userId) {
        return reviewRepository.countByUserIdAndUseTrue(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<ReviewStoreResponseVo, ReviewStoreSummaryVo> findStoreReviews(Long storeId, int page) {
        int safePage = Math.max(page, 0);
        StoreRatingVo rating = findRatings(List.of(storeId)).getOrDefault(storeId, StoreRatingVo.none(storeId));
        Map<Integer, Long> counts = reviewMapper.countByRating(storeId).stream()
                .collect(Collectors.toMap(ReviewRatingCountRowVo::rating, ReviewRatingCountRowVo::reviewCount));
        Map<Integer, Long> ratingCounts = IntStream.rangeClosed(1, MAX_RATING).boxed()
                .collect(Collectors.toMap(Function.identity(), value -> counts.getOrDefault(value, 0L)));
        List<ReviewStoreResponseVo> items = reviewMapper
                .findStoreReviews(storeId, offset(safePage), PageResponseVo.PAGE_SIZE).stream()
                .map(row -> new ReviewStoreResponseVo(row.reviewId(),
                        row.withdrawn() ? row.userName() : MaskingUtils.maskName(row.userName()),
                        row.rating(), row.content(), summary(row), row.writtenAt()))
                .toList();
        return PageResponseVo.of(items, safePage, rating.reviewCount(),
                new ReviewStoreSummaryVo(rating.averageRating(), ratingCounts));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, StoreRatingVo> findRatings(Collection<Long> storeIds) {
        return storeIds.isEmpty() ? Map.of() : reviewMapper.findRatings(storeIds).stream()
                .collect(Collectors.toMap(StoreRatingVo::storeId, Function.identity()));
    }

    @Override
    @Transactional
    public void deleteByOrderIds(List<Long> orderIds) {
        reviewRepository.deleteByOrderIds(orderIds);
    }

    private List<ReviewMyResponseVo> toMyResponses(List<ReviewRowVo> rows) {
        Map<Long, Long> images = imageFileIds(rows.stream().map(ReviewRowVo::storeImageGroupId));
        return rows.stream()
                .map(row -> new ReviewMyResponseVo(row.reviewId(), row.storeId(), row.storeName(),
                        imageUrl(images, row.storeImageGroupId()), summary(row), row.orderedAt(), row.rating(),
                        row.content(), row.writtenAt()))
                .toList();
    }

    private Map<Long, Long> imageFileIds(Stream<Long> groupIds) {
        return fileService.findActiveFileIds(groupIds.filter(Objects::nonNull).distinct().toList());
    }

    private static String imageUrl(Map<Long, Long> images, Long groupId) {
        return FileUrls.of(groupId == null ? null : images.get(groupId));
    }

    private static String summary(ReviewRowVo row) {
        return OrderMenuSummary.of(row.firstMenuName(), row.firstQuantity(), row.lineCount());
    }

    private static long offset(int page) {
        return (long) page * PageResponseVo.PAGE_SIZE;
    }

    private OffsetDateTime writableSince() {
        return OffsetDateTime.now(clock).minusDays(WRITABLE_DAYS);
    }

    private ReviewEntity requireReview(Long userId, Long reviewId) {
        return reviewRepository.findByReviewIdAndUserIdAndUseTrue(reviewId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
    }
}
