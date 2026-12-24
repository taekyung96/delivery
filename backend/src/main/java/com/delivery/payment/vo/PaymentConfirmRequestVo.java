package com.delivery.payment.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 결제 승인 요청. 토스가 성공 주소에 붙여 준 값이다.
 *
 * @param amount 저장된 주문 금액과 비교하는 데만 쓴다
 */
public record PaymentConfirmRequestVo(
        @NotBlank @Size(max = 200) String paymentKey,
        @NotBlank @Size(max = 64) String orderNo,
        @NotNull Long amount) {

    /** 결제 키가 로그에 남지 않게 한다. */
    @Override
    public String toString() {
        return "PaymentConfirmRequestVo[orderNo=" + orderNo + "]";
    }
}
