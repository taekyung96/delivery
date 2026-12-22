package com.delivery.file.repository;

import com.delivery.file.entity.AttachFileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 첨부파일 저장·조회.
 */
public interface AttachFileRepository extends JpaRepository<AttachFileEntity, Long> {

    @Query("select f from AttachFileEntity f where f.attachFileGroupId = :groupId and f.use = true "
            + "order by f.sortOrder asc")
    List<AttachFileEntity> findActiveByGroupIdOrderBySortOrder(@Param("groupId") Long groupId);

    @Query("select f from AttachFileEntity f where f.attachFileGroupId in :groupIds and f.use = true "
            + "order by f.sortOrder asc")
    List<AttachFileEntity> findActiveByGroupIdsOrderBySortOrder(@Param("groupIds") Collection<Long> groupIds);

    /** 조회 API(GET /api/files/{id})용 — 삭제 표시(use_yn='N')된 파일은 없는 것처럼 취급한다. */
    @Query("select f from AttachFileEntity f where f.attachFileId = :attachFileId and f.use = true")
    Optional<AttachFileEntity> findActiveById(@Param("attachFileId") Long attachFileId);
}
