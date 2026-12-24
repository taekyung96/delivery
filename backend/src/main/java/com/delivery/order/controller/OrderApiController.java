package com.delivery.order.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.order.service.OrderCustomerService;
import com.delivery.order.vo.OrderCancelRequestVo;
import com.delivery.order.vo.OrderCreateRequestVo;
import com.delivery.order.vo.OrderCreateResponseVo;
import com.delivery.order.vo.OrderCustomerDetailResponseVo;
import com.delivery.order.vo.OrderCustomerListItemResponseVo;
import com.delivery.order.vo.OrderQuoteRequestVo;
import com.delivery.order.vo.OrderQuoteResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 손님 주문 API. 금액 미리보기만 로그인 없이 쓴다.
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderApiController {

    private final OrderCustomerService orderCustomerService;

    @PostMapping("/quote")
    public ApiResponse<OrderQuoteResponseVo> quote(@Valid @RequestBody OrderQuoteRequestVo request) {
        return ApiResponse.success(orderCustomerService.quote(request));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<OrderCreateResponseVo> createOrder(@AuthenticationPrincipal AuthUser customer,
            @Valid @RequestBody OrderCreateRequestVo request) {
        return ApiResponse.success(orderCustomerService.createOrder(customer.userId(), request));
    }

    /** @param unfinished true면 탈퇴를 막는, 끝나지 않은 주문만 */
    @GetMapping
    public ApiResponse<List<OrderCustomerListItemResponseVo>> getMyOrders(@AuthenticationPrincipal AuthUser customer,
            @RequestParam(defaultValue = "false") boolean unfinished) {
        return ApiResponse.success(unfinished
                ? orderCustomerService.findUnfinishedOrders(customer.userId())
                : orderCustomerService.findMyOrders(customer.userId()));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderCustomerDetailResponseVo> getMyOrder(@AuthenticationPrincipal AuthUser customer,
            @PathVariable String orderNo) {
        return ApiResponse.success(orderCustomerService.findMyOrder(customer.userId(), orderNo));
    }

    @Idempotent
    @PostMapping("/{orderNo}/cancel")
    public ApiResponse<Void> cancel(@AuthenticationPrincipal AuthUser customer, @PathVariable String orderNo,
            @Valid @RequestBody OrderCancelRequestVo request) {
        orderCustomerService.cancel(customer.userId(), orderNo, request.reasonCode(), request.memo());
        return ApiResponse.success(null);
    }
}
