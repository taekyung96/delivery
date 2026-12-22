package com.delivery.audit.vo;

import com.delivery.audit.entity.AuditAction;

import java.time.OffsetDateTime;

/** 작업 기록 1건. 적을 내용이 없으면 detail은 null이다. */
public record AdminAuditItemResponseVo(Long auditLogId, OffsetDateTime createdAt, String adminName,
        AuditAction action, String actionLabel, String targetName, String detail, String maskedIp) {
}
