package com.delivery.auth.repository;

import com.delivery.auth.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Refresh 토큰 저장·폐기. 폐기는 조건부 UPDATE로 해서 WAS 여러 대의 동시 재발급 중 하나만 성공시킨다.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {

    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    /** 아직 폐기되지 않았을 때만 폐기한다. 반환값 0 = 이미 폐기된 토큰. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.revoked = true, r.updatedAt = :now "
            + "where r.id = :id and r.revoked = false")
    int revokeIfActive(@Param("id") Long id, @Param("now") OffsetDateTime now);

    /** 회원의 유효한 Refresh 토큰을 모두 폐기한다 (재사용 감지 시). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.revoked = true, r.updatedAt = :now "
            + "where r.memberId = :memberId and r.revoked = false")
    int revokeAllByMemberId(@Param("memberId") Long memberId, @Param("now") OffsetDateTime now);
}
