package com.delivery.menu.vo;

/**
 * 품절 상태 전환 요청. 저장 버튼과 무관하게 즉시 반영한다 (D3).
 */
public record MenuSoldOutRequestVo(boolean soldOut) {
}
