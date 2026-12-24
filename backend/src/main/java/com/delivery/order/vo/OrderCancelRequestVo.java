package com.delivery.order.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 손님 주문 취소 요청.
 *
 * @param reasonCode 코드 그룹 CANCEL_REASON의 사용 중인 코드
 * @param memo       직접 적은 사유. 없으면 null
 */
public record OrderCancelRequestVo(@NotBlank String reasonCode, @Size(max = 100) String memo) {

    /** 직접 적은 사유가 로그에 남지 않게 한다. */
    @Override
    public String toString() {
        return "OrderCancelRequestVo[reasonCode=" + reasonCode + "]";
    }
}
