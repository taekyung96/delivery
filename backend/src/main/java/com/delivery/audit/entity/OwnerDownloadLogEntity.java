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

/** 사장님 엑셀 다운로드 기록. 추가 전용이라 updated_at이 없고 BaseTimeEntity를 쓰지 않는다. */
@Entity
@Table(name = "tb_owner_download_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OwnerDownloadLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "owner_download_log_id")
    private Long ownerDownloadLogId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "download_type", nullable = false, length = 30)
    private OwnerDownloadType downloadType;

    @Column(name = "download_condition", nullable = false, length = 200)
    private String downloadCondition;

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "client_ip", nullable = false, length = 45)
    private String clientIp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Builder
    private OwnerDownloadLogEntity(Long ownerUserId, OwnerDownloadType downloadType, String downloadCondition,
            int rowCount, String clientIp, OffsetDateTime createdAt) {
        this.ownerUserId = ownerUserId;
        this.downloadType = downloadType;
        this.downloadCondition = downloadCondition;
        this.rowCount = rowCount;
        this.clientIp = clientIp;
        this.createdAt = createdAt;
    }
}
