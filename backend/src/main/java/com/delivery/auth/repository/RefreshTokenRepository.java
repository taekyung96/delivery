package com.delivery.auth.repository;

import com.delivery.auth.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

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

    /** 본인의 살아 있는 토큰이고 마지막 사용이 기준 안일 때만 사용 일시를 지금으로 바꾼다. 반환값 0 = 대상 아님. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.lastActiveAt = :now, r.updatedAt = :now "
            + "where r.tokenHash = :tokenHash and r.userId = :userId and r.revoked = false "
            + "and r.expiresAt > :now and r.lastActiveAt > :activeAfter")
    int touchIfActive(@Param("tokenHash") String tokenHash, @Param("userId") Long userId,
                      @Param("now") OffsetDateTime now, @Param("activeAfter") OffsetDateTime activeAfter);

    /**
     * 회원의 유효한 Refresh 토큰을 모두 폐기한다 (재사용 감지 시). 활성 트랜잭션이 없는 호출부(비밀번호
     * 변경 API 대입 차단 등, 바깥 트랜잭션의 롤백과 무관하게 커밋돼야 하는 경로)에서도 바로 쓸 수 있도록
     * 메서드 자체에 @Transactional을 둔다 — 이미 트랜잭션이 있으면 그대로 참여한다.
     */
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.revoked = true, r.updatedAt = :now "
            + "where r.userId = :userId and r.revoked = false")
    int revokeAllByUserId(@Param("userId") Long userId, @Param("now") OffsetDateTime now);

    @Modifying
    @Query("delete from RefreshTokenEntity t where t.expiresAt < :now")
    int deleteExpired(@Param("now") OffsetDateTime now);
}
