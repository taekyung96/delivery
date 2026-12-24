package com.delivery.user.controller;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.user.service.MyService;
import com.delivery.user.vo.MyInfoResponseVo;
import com.delivery.user.vo.MyNameChangeRequestVo;
import com.delivery.user.vo.UserAddressResponseVo;
import com.delivery.user.vo.UserAddressSaveRequestVo;
import com.delivery.user.vo.UserAddressSaveResponseVo;
import jakarta.servlet.http.HttpServletResponse;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 손님 내 정보·배송지 API.
 */
@RestController
@RequestMapping("/api/my")
@RequiredArgsConstructor
public class MyApiController {

    private final MyService myService;
    private final AuthCookieManager authCookieManager;

    @GetMapping
    public ApiResponse<MyInfoResponseVo> getMyInfo(@AuthenticationPrincipal AuthUser customer) {
        return ApiResponse.success(myService.findMyInfo(customer.userId()));
    }

    @DeleteMapping
    public ApiResponse<Void> withdraw(@AuthenticationPrincipal AuthUser customer, HttpServletResponse response) {
        myService.withdraw(customer.userId());
        authCookieManager.clear(response);
        return ApiResponse.success(null);
    }

    @PutMapping("/name")
    public ApiResponse<Void> changeName(@AuthenticationPrincipal AuthUser customer,
            @Valid @RequestBody MyNameChangeRequestVo request) {
        myService.changeName(customer.userId(), request.userName());
        return ApiResponse.success(null);
    }

    @GetMapping("/addresses")
    public ApiResponse<List<UserAddressResponseVo>> getAddresses(@AuthenticationPrincipal AuthUser customer) {
        return ApiResponse.success(myService.findAddresses(customer.userId()));
    }

    @GetMapping("/addresses/{userAddressId}")
    public ApiResponse<UserAddressResponseVo> getAddress(@AuthenticationPrincipal AuthUser customer,
            @PathVariable Long userAddressId) {
        return ApiResponse.success(myService.findAddress(customer.userId(), userAddressId));
    }

    @Idempotent
    @PostMapping("/addresses")
    public ApiResponse<UserAddressSaveResponseVo> addAddress(@AuthenticationPrincipal AuthUser customer,
            @Valid @RequestBody UserAddressSaveRequestVo request) {
        return ApiResponse.success(myService.addAddress(customer.userId(), request));
    }

    @PutMapping("/addresses/{userAddressId}")
    public ApiResponse<Void> changeAddress(@AuthenticationPrincipal AuthUser customer,
            @PathVariable Long userAddressId, @Valid @RequestBody UserAddressSaveRequestVo request) {
        myService.changeAddress(customer.userId(), userAddressId, request);
        return ApiResponse.success(null);
    }

    @PutMapping("/addresses/{userAddressId}/default")
    public ApiResponse<Void> changeDefaultAddress(@AuthenticationPrincipal AuthUser customer,
            @PathVariable Long userAddressId) {
        myService.changeDefaultAddress(customer.userId(), userAddressId);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/addresses/{userAddressId}")
    public ApiResponse<Void> deleteAddress(@AuthenticationPrincipal AuthUser customer,
            @PathVariable Long userAddressId) {
        myService.deleteAddress(customer.userId(), userAddressId);
        return ApiResponse.success(null);
    }
}
