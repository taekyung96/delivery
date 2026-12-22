package com.delivery.audit.repository;

import com.delivery.audit.entity.AdminAuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLogEntity, Long> {
}
