package com.delivery.audit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/** 운영자 작업 기록. 추가 전용이라 updated_at이 없고 BaseTimeEntity를 쓰지 않는다. */
@Entity
@Table(name = "tb_admin_audit_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "admin_audit_log_id")
    private Long adminAuditLogId;

    @Column(name = "admin_user_id", nullable = false)
    private Long adminUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "audit_action", nullable = false, length = 40)
    private AuditAction auditAction;

    @Column(name = "target_name", nullable = false, length = 200)
    private String targetName;

    @Column(name = "audit_detail", length = 500)
    private String auditDetail;

    @Column(name = "client_ip", nullable = false, length = 45)
    private String clientIp;

    /** 대상이 운영자일 때만 값이 있다. */
    @Column(name = "target_user_id")
    private Long targetUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Builder
    private AdminAuditLogEntity(Long adminUserId, AuditAction auditAction, String targetName, String auditDetail,
            String clientIp, OffsetDateTime createdAt, Long targetUserId) {
        this.adminUserId = adminUserId;
        this.auditAction = auditAction;
        this.targetName = targetName;
        this.auditDetail = auditDetail;
        this.clientIp = clientIp;
        this.createdAt = createdAt;
        this.targetUserId = targetUserId;
    }
}
