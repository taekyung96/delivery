package com.delivery.user.vo;

/**
 * 상태별 사장님 수. 검색어(q)만 반영하고 상태 필터는 무시한다 (D6) — 필터 칩 건수를 한 번에 그리기 위해서다.
 */
public record OwnerStatusCountsVo(long all, long active, long pending, long suspended) {
}
