package com.delivery.auth.vo;

/** 로그인 결과별 건수. 검색어·기간만 반영한다. */
public record LoginHistoryCountsVo(long all, long success, long fail) {
}
