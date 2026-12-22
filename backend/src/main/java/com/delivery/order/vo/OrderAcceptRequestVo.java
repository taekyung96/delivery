package com.delivery.order.vo;

import jakarta.validation.constraints.NotNull;

/**
 * 주문 수락 요청.
 *
 * @param cookMinutes 조리 예상 시간(분) — 10~60, 10분 단위
 */
public record OrderAcceptRequestVo(@NotNull Integer cookMinutes) {
}
