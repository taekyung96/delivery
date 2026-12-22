package com.delivery.audit.vo;

import com.delivery.audit.entity.AuditAction;

import java.time.OffsetDateTime;

/** 작업 기록 조회 1행 (AdminAuditMapper). IP는 원문이다. */
public record AdminAuditRowVo(Long auditLogId, OffsetDateTime createdAt, String adminName, AuditAction action,
        String targetName, String detail, String clientIp) {
}
