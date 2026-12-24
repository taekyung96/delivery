package com.delivery.audit.vo;

/** 묶음별 건수. 검색어·기간만 반영한다. */
public record AdminAuditCountsVo(long all, long account, long mail, long notice, long order, long setting) {
}
