package com.delivery.file.repository;

import com.delivery.file.entity.AttachFileGroupEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 첨부파일 그룹 저장·조회.
 */
public interface AttachFileGroupRepository extends JpaRepository<AttachFileGroupEntity, Long> {

    /** 파일 수 제한을 지키려고 묶음 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from AttachFileGroupEntity g where g.attachFileGroupId = :groupId")
    Optional<AttachFileGroupEntity> findByIdForUpdate(@Param("groupId") Long groupId);
}
