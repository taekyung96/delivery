package com.delivery.payment.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.global.response.ApiResponse;
import com.delivery.payment.service.PaymentService;
import com.delivery.payment.vo.RefundRetryResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 운영자 결제 API. 주문 조회 화면에서 쓴다.
 */
@RequireMenu(AdminMenu.ORDER)
@RestController
@RequestMapping("/api/admin/orders/{orderId}/refund")
@RequiredArgsConstructor
public class PaymentAdminApiController {

    private final PaymentService paymentService;

    /** 전액 취소는 토스에서 두 번 처리되지 않아 @Idempotent를 쓰지 않는다. */
    @PostMapping("/retry")
    public ApiResponse<RefundRetryResponseVo> retry(@PathVariable Long orderId) {
        return ApiResponse.success(paymentService.retryRefund(orderId));
    }
}
