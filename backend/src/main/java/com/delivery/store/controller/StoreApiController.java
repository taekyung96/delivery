package com.delivery.store.controller;

import com.delivery.global.response.ApiResponse;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 손님 가게 조회 API. 로그인하지 않아도 볼 수 있다.
 */
@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreApiController {

    private final StoreService storeService;

    @GetMapping
    public ApiResponse<List<StoreDetailResponseVo>> getStores() {
        return ApiResponse.success(storeService.findCustomerStores());
    }

    @GetMapping("/{storeId}")
    public ApiResponse<StoreDetailResponseVo> getStore(@PathVariable Long storeId) {
        return ApiResponse.success(storeService.requireCustomerStore(storeId));
    }
}
