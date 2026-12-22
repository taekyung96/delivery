package com.delivery.store.vo;

/** 영업 상태별 가게 수. 검색어만 반영한다. */
public record StoreAdminCountsVo(long all, long open, long closed) {
}
