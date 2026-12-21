package com.delivery.user.repository;

import com.delivery.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 회원 저장·조회.
 */
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUserEmailHash(String userEmailHash);

    boolean existsByUserEmailHash(String userEmailHash);

    /** 요청마다 조회하는 JWT 필터용 — 이메일 복호화 없이 두 컬럼만 읽는 가벼운 투영(projection) (A2). */
    Optional<UserAuthStatusView> findByUserId(Long userId);
}
