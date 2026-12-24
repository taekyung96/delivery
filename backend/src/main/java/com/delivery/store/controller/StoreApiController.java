package com.delivery.store.controller;

import com.delivery.global.response.ApiResponse;
import com.delivery.review.service.ReviewService;
import com.delivery.review.vo.StoreRatingVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreCustomerResponseVo;
import com.delivery.store.vo.StoreDetailResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 손님 가게 조회 API. 로그인하지 않아도 볼 수 있다.
 */
@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreApiController {

    private final StoreService storeService;
    private final ReviewService reviewService;

    @GetMapping
    public ApiResponse<List<StoreCustomerResponseVo>> getStores() {
        return ApiResponse.success(withRatings(storeService.findCustomerStores()));
    }

    @GetMapping("/{storeId}")
    public ApiResponse<StoreCustomerResponseVo> getStore(@PathVariable Long storeId) {
        return ApiResponse.success(withRatings(List.of(storeService.requireCustomerStore(storeId))).getFirst());
    }

    private List<StoreCustomerResponseVo> withRatings(List<StoreDetailResponseVo> stores) {
        Map<Long, StoreRatingVo> ratings = reviewService.findRatings(
                stores.stream().map(StoreDetailResponseVo::storeId).toList());
        return stores.stream()
                .map(store -> StoreCustomerResponseVo.of(store,
                        ratings.getOrDefault(store.storeId(), StoreRatingVo.none(store.storeId()))))
                .toList();
    }
}
