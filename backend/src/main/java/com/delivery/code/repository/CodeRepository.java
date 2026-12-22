package com.delivery.code.repository;

import com.delivery.code.entity.CodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 코드 조회·저장.
 */
public interface CodeRepository extends JpaRepository<CodeEntity, CodeEntity.CodeId> {

    /** 사용 안 함 항목까지 표시 순서대로. */
    List<CodeEntity> findByGroupCodeOrderBySortOrderAscCodeAsc(String groupCode);

    long countByGroupCode(String groupCode);

    @Query("select case when count(c) > 0 then true else false end from CodeEntity c "
            + "where c.groupCode = :groupCode and c.code = :code and c.use = true")
    boolean existsActiveByGroupCodeAndCode(@Param("groupCode") String groupCode, @Param("code") String code);
}
