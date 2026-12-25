package com.delivery.audit.repository;

import com.delivery.audit.entity.OwnerDownloadLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;

public interface OwnerDownloadLogRepository extends JpaRepository<OwnerDownloadLogEntity, Long> {

    @Modifying
    @Query("DELETE FROM OwnerDownloadLogEntity log WHERE log.createdAt < :before")
    int deleteBefore(@Param("before") OffsetDateTime before);
}
