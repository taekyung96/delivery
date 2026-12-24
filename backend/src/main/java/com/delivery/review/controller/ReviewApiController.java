package com.delivery.review.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import com.delivery.review.service.ReviewService;
import com.delivery.review.vo.ReviewChangeRequestVo;
import com.delivery.review.vo.ReviewMyResponseVo;
import com.delivery.review.vo.ReviewOrderResponseVo;
import com.delivery.review.vo.ReviewSaveResponseVo;
import com.delivery.review.vo.ReviewStoreResponseVo;
import com.delivery.review.vo.ReviewStoreSummaryVo;
import com.delivery.review.vo.ReviewWriteRequestVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 손님 리뷰 API. 가게 리뷰 조회만 로그인 없이 쓴다.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewApiController {

    private final ReviewService reviewService;

    @GetMapping("/stores/{storeId}/reviews")
    public ApiResponse<PageResponseVo<ReviewStoreResponseVo, ReviewStoreSummaryVo>> getStoreReviews(
            @PathVariable Long storeId, @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(reviewService.findStoreReviews(storeId, page));
    }

    @GetMapping("/my/reviews/writable")
    public ApiResponse<List<ReviewOrderResponseVo>> getWritableOrders(@AuthenticationPrincipal AuthUser customer) {
        return ApiResponse.success(reviewService.findWritableOrders(customer.userId()));
    }

    @GetMapping("/my/reviews")
    public ApiResponse<PageResponseVo<ReviewMyResponseVo, Void>> getMyReviews(
            @AuthenticationPrincipal AuthUser customer, @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(reviewService.findMyReviews(customer.userId(), page));
    }

    @GetMapping("/my/reviews/{reviewId}")
    public ApiResponse<ReviewMyResponseVo> getMyReview(@AuthenticationPrincipal AuthUser customer,
            @PathVariable Long reviewId) {
        return ApiResponse.success(reviewService.findMyReview(customer.userId(), reviewId));
    }

    @Idempotent
    @PostMapping("/my/reviews")
    public ApiResponse<ReviewSaveResponseVo> write(@AuthenticationPrincipal AuthUser customer,
            @Valid @RequestBody ReviewWriteRequestVo request) {
        return ApiResponse.success(reviewService.write(customer.userId(), request));
    }

    @PutMapping("/my/reviews/{reviewId}")
    public ApiResponse<Void> change(@AuthenticationPrincipal AuthUser customer, @PathVariable Long reviewId,
            @Valid @RequestBody ReviewChangeRequestVo request) {
        reviewService.change(customer.userId(), reviewId, request);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/my/reviews/{reviewId}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthUser customer, @PathVariable Long reviewId) {
        reviewService.delete(customer.userId(), reviewId);
        return ApiResponse.success(null);
    }
}
