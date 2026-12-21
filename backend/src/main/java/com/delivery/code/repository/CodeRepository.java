package com.delivery.code.repository;

import com.delivery.code.entity.CodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 코드 조회. 화면에는 사용 중(use_yn='Y')인 코드만, 표시 순서대로 내려준다.
 */
public interface CodeRepository extends JpaRepository<CodeEntity, CodeEntity.CodeId> {

    @Query("select c from CodeEntity c where c.groupCode = :groupCode and c.use = true order by c.sortOrder asc")
    List<CodeEntity> findActiveByGroupCode(@Param("groupCode") String groupCode);

    @Query("select case when count(c) > 0 then true else false end from CodeEntity c "
            + "where c.groupCode = :groupCode and c.code = :code and c.use = true")
    boolean existsActiveByGroupCodeAndCode(@Param("groupCode") String groupCode, @Param("code") String code);
}
