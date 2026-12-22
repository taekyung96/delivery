package com.delivery.sales.vo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 주간 정산의 상태와 화면 라벨. 저장하지 않고 조회할 때 날짜로 정한다.
 */
@Getter
@RequiredArgsConstructor
public enum SettlementStatus {

    CALCULATING("계산 중"),
    SCHEDULED("예정"),
    SETTLED("정산 완료");

    private final String label;
}
