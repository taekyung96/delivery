package com.delivery.audit.vo;

import com.delivery.audit.entity.AuditAction;

/** 작업 종류별 건수 1행. */
public record AdminAuditActionCountRowVo(AuditAction action, long total) {
}
