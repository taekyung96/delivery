package com.delivery.order.vo;

import jakarta.validation.constraints.NotBlank;

/**
 * 주문 거절 요청.
 *
 * @param reasonCode 코드 그룹 REJECT_REASON의 사용 중인 코드
 */
public record OrderRejectRequestVo(@NotBlank String reasonCode) {
}
