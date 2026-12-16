package com.delivery.user.repository;

import com.delivery.user.entity.UserPasswordHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 비밀번호 변경 이력 저장·조회.
 */
public interface UserPasswordHistoryRepository extends JpaRepository<UserPasswordHistoryEntity, Long> {

    /** 최근 비밀번호 재사용 금지(A3) 검사용 — 가장 최근 3건. */
    List<UserPasswordHistoryEntity> findTop3ByUserIdOrderByCreatedAtDesc(Long userId);
}
