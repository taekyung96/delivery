package com.delivery.payment.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.response.ApiResponse;
import com.delivery.payment.service.PaymentService;
import com.delivery.payment.vo.PaymentConfirmRequestVo;
import com.delivery.payment.vo.PaymentResultResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 손님 결제 API.
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentApiController {

    private final PaymentService paymentService;

    /** 결제를 승인한다. 같은 주문의 중복 요청은 tb_payment의 주문당 1건 제약으로 막아 @Idempotent를 쓰지 않는다. */
    @PostMapping("/confirm")
    public ApiResponse<PaymentResultResponseVo> confirm(@AuthenticationPrincipal AuthUser customer,
            @Valid @RequestBody PaymentConfirmRequestVo request) {
        return ApiResponse.success(paymentService.confirm(customer.userId(), request));
    }
}
