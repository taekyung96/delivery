package com.delivery.order.vo;

import com.delivery.global.util.TextUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 주문 만들기 요청.
 *
 * @param expectedTotalAmount 손님이 화면에서 본 총 금액. 서버가 계산한 금액과 비교하는 데만 쓴다
 */
public record OrderCreateRequestVo(
        @NotNull Long storeId,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderCartItemRequestVo> items,
        @NotBlank @Size(max = 200) String deliveryAddress,
        @Size(max = 100) String deliveryAddressDetail,
        @NotNull @Pattern(regexp = TextUtils.PHONE_PATTERN) String receiverPhone,
        @Size(max = 200) String requestMemo,
        @NotNull Long expectedTotalAmount) {

    /** 배송지·연락처가 로그에 남지 않게 한다. */
    @Override
    public String toString() {
        return "OrderCreateRequestVo[storeId=" + storeId + "]";
    }
}
