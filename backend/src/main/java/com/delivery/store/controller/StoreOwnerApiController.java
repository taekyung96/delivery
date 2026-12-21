package com.delivery.store.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.response.ApiResponse;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import com.delivery.store.vo.StoreOpenRequestVo;
import com.delivery.store.vo.StoreSaveRequestVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 사장님 가게 관리 API. 로그인한 사장님의 가게만 다룬다 — 경로에 storeId를 받지 않는다.
 */
@RestController
@RequestMapping("/api/owner/store")
@RequiredArgsConstructor
public class StoreOwnerApiController {

    private final StoreService storeService;

    @GetMapping
    public ApiResponse<StoreDetailResponseVo> getMyStore(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(storeService.findMyStore(owner.userId()).orElse(null));
    }

    @PutMapping
    public ApiResponse<StoreDetailResponseVo> saveMyStore(@AuthenticationPrincipal AuthUser owner,
                                                            @Valid @RequestBody StoreSaveRequestVo request) {
        return ApiResponse.success(storeService.saveMyStore(owner.userId(), request));
    }

    @PatchMapping("/open")
    public ApiResponse<StoreDetailResponseVo> changeOpen(@AuthenticationPrincipal AuthUser owner,
                                                           @Valid @RequestBody StoreOpenRequestVo request) {
        return ApiResponse.success(storeService.changeOpen(owner.userId(), request.open()));
    }

    @PutMapping("/image")
    public ApiResponse<StoreDetailResponseVo> changeImage(@AuthenticationPrincipal AuthUser owner,
                                                            @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(storeService.changeImage(owner.userId(), file));
    }
}
