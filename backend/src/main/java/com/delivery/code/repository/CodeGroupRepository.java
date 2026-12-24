package com.delivery.code.repository;

import com.delivery.code.entity.CodeGroupEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CodeGroupRepository extends JpaRepository<CodeGroupEntity, String> {

    /** 같은 묶음의 항목 변경을 차례로 처리하려고 묶음 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from CodeGroupEntity g where g.groupCode = :groupCode")
    Optional<CodeGroupEntity> findWithLock(@Param("groupCode") String groupCode);
}
