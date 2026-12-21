package com.delivery.file.repository;

import com.delivery.file.entity.AttachFileGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 첨부파일 그룹 저장·조회.
 */
public interface AttachFileGroupRepository extends JpaRepository<AttachFileGroupEntity, Long> {
}
