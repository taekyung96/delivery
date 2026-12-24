package com.delivery.user.repository;

import com.delivery.user.entity.UserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 회원 저장·조회.
 */
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUserEmailHash(String userEmailHash);

    /** 같은 회원의 정보 변경을 차례로 처리하려고 회원 행을 잠근다. 이용할 수 없는 회원은 빈 값. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u.userId from UserEntity u where u.userId = :userId "
            + "and u.userStatus = com.delivery.user.entity.UserStatus.ACTIVE")
    Optional<Long> lockByUserId(@Param("userId") Long userId);

    boolean existsByUserEmailHash(String userEmailHash);

    /** 요청마다 조회하는 JWT 필터용 — 이메일 복호화 없이 두 컬럼만 읽는 가벼운 투영(projection) (A2). */
    Optional<UserAuthStatusView> findByUserId(Long userId);
}
