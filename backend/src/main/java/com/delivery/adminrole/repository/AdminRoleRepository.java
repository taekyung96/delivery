package com.delivery.adminrole.repository;

import com.delivery.adminrole.entity.AdminRoleEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AdminRoleRepository extends JpaRepository<AdminRoleEntity, Long> {

    /** 권한·운영자·메뉴를 바꾸는 트랜잭션이 가장 먼저 잠그는 행 (ADR 0037). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from AdminRoleEntity r where r.master = true")
    AdminRoleEntity lockMaster();

    @Query("select r.adminRoleId from AdminRoleEntity r where r.master = true")
    Long findMasterId();

    boolean existsByRoleName(String roleName);
}
