package com.delivery.mail.vo;

/** 결과별 이력 수. 검색어·기간만 반영하고 결과 필터는 무시한다. */
public record MailHistoryCountsVo(long all, long success, long fail) {
}
