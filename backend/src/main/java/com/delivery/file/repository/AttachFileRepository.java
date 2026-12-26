package com.delivery.file.repository;

import com.delivery.file.entity.AttachFileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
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

    /** 조회 API(GET /api/files/{id})용 — 삭제 표시된 파일과 비공개 묶음의 파일은 없는 것처럼 취급한다. */
    @Query("select f from AttachFileEntity f, AttachFileGroupEntity g where f.attachFileId = :attachFileId "
            + "and f.use = true and g.attachFileGroupId = f.attachFileGroupId and g.publicAccess = true")
    Optional<AttachFileEntity> findActiveById(@Param("attachFileId") Long attachFileId);

    /** 묶음과 파일 ID가 모두 맞는 사용 중 파일. */
    @Query("select f from AttachFileEntity f where f.attachFileId = :attachFileId "
            + "and f.attachFileGroupId = :groupId and f.use = true")
    Optional<AttachFileEntity> findActiveInGroup(@Param("groupId") Long groupId,
            @Param("attachFileId") Long attachFileId);

    /** 기준 일시 전에 사용 안 함으로 바뀐 파일. */
    @Query("select f from AttachFileEntity f where f.use = false and f.updatedAt < :before")
    List<AttachFileEntity> findUnusedBefore(@Param("before") OffsetDateTime before);
}
