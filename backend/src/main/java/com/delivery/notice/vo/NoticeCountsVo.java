package com.delivery.notice.vo;

/** 상태별 건수. */
public record NoticeCountsVo(long total, long active, long scheduled, long ended) {
}
