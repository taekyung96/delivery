package com.delivery.auth.repository;

import com.delivery.auth.entity.PasswordSetupTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 비밀번호 설정 토큰 저장·조회.
 */
public interface PasswordSetupTokenRepository extends JpaRepository<PasswordSetupTokenEntity, Long> {

    Optional<PasswordSetupTokenEntity> findByTokenHash(String tokenHash);

    /** 새로 발급하기 전, 그 회원의 기존 미사용 토큰을 모두 사용 처리한다 (S6). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update PasswordSetupTokenEntity t set t.used = true, t.updatedAt = :now "
            + "where t.userId = :userId and t.used = false")
    int invalidateActiveTokensForUser(@Param("userId") Long userId, @Param("now") OffsetDateTime now);

    @Modifying
    @Query("delete from PasswordSetupTokenEntity t where t.expiresAt < :now")
    int deleteExpired(@Param("now") OffsetDateTime now);
}
