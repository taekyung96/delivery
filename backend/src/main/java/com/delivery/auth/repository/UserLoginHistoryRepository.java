package com.delivery.auth.repository;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 로그인 시도 이력 저장·조회.
 */
public interface UserLoginHistoryRepository extends JpaRepository<UserLoginHistoryEntity, Long> {

    /**
     * 이메일 로그인 잠금 계산(D1)의 기준점 후보 — 이 이메일 해시의 성공 또는 LOCK_STARTED 행을 최신순으로.
     * 호출하는 쪽에서 {@code Pageable}을 1건으로 제한해 가장 최근 1건만 꺼낸다.
     * idx_tb_user_login_history_user_email_hash_created_at을 탄다.
     */
    @Query("select h from UserLoginHistoryEntity h "
            + "where h.userEmailHash = :userEmailHash and h.loginType = :loginType "
            + "and (h.success = true or h.failureReason = :lockStarted) "
            + "order by h.createdAt desc")
    List<UserLoginHistoryEntity> findResetPointCandidates(@Param("userEmailHash") String userEmailHash,
                                                           @Param("loginType") LoginType loginType,
                                                           @Param("lockStarted") String lockStarted,
                                                           Pageable pageable);

    /**
     * 기준점이 없을 때(한 번도 성공·잠금이 없었을 때) 전체 실패 수(비밀번호·2차 인증 코드 불일치).
     * LOCKED·LOCK_STARTED 행은 세지 않아, 잠금 중에 아무리 많이 시도해도 이 수가 늘지 않는다.
     */
    @Query("select count(h) from UserLoginHistoryEntity h "
            + "where h.userEmailHash = :userEmailHash and h.loginType = :loginType "
            + "and h.failureReason in :countedReasons")
    long countBadCredentials(@Param("userEmailHash") String userEmailHash,
                              @Param("loginType") LoginType loginType,
                              @Param("countedReasons") Collection<String> countedReasons);

    /**
     * 기준점(resetPointAt) 이후의 실패 수(비밀번호·2차 인증 코드 불일치).
     * resetPointAt 파라미터를 {@code IS NULL} 비교에도 쓰면 PostgreSQL 드라이버가 파라미터 타입을 추론하지
     * 못해({@code could not determine data type of parameter}) 기준점 유무로 쿼리를 나눴다.
     */
    @Query("select count(h) from UserLoginHistoryEntity h "
            + "where h.userEmailHash = :userEmailHash and h.loginType = :loginType "
            + "and h.failureReason in :countedReasons and h.createdAt > :resetPointAt")
    long countBadCredentialsAfter(@Param("userEmailHash") String userEmailHash,
                                   @Param("loginType") LoginType loginType,
                                   @Param("countedReasons") Collection<String> countedReasons,
                                   @Param("resetPointAt") OffsetDateTime resetPointAt);

    /**
     * userId 기준 특정 실패 사유의 최근(시간 창 내) 건수 — 로그인 잠금(D1, 이메일 해시 기준)과는 별개의 계수다.
     * 비밀번호 변경 API로 현재 비밀번호를 대입하는 시도를 세는 데 쓴다.
     */
    @Query("select count(h) from UserLoginHistoryEntity h "
            + "where h.userId = :userId and h.failureReason = :failureReason and h.createdAt > :since")
    long countByUserIdAndFailureReasonSince(@Param("userId") Long userId,
                                             @Param("failureReason") String failureReason,
                                             @Param("since") OffsetDateTime since);

    /** 한 IP의 최근 실패 수. idx_tb_user_login_history_created_at을 탄다. */
    long countByClientIpAndFailureReasonInAndCreatedAtAfter(String clientIp, Collection<String> failureReasons,
                                                            OffsetDateTime since);

    /** IPv6에서 온 최근 실패의 IP 목록. 실패 1건에 1개씩이다. */
    @Query("select h.clientIp from UserLoginHistoryEntity h "
            + "where h.clientIp like '%:%' and h.failureReason in :failureReasons and h.createdAt > :since")
    List<String> findIpv6FailuresAfter(@Param("failureReasons") Collection<String> failureReasons,
                                       @Param("since") OffsetDateTime since);

    /** userId의 로그인 시도를 최신순으로. 운영자 상세 화면(D4)이 {@code Pageable}로 건수를 제한해 부른다. */
    List<UserLoginHistoryEntity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    /** 같은 이메일의 로그인 실패 처리를 한 번에 하나씩 하도록 트랜잭션 잠금을 잡는다. */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(hashtextextended('login:' || :userEmailHash, 0)) AS text)",
            nativeQuery = true)
    String lockAttempts(@Param("userEmailHash") String userEmailHash);

    @Modifying
    @Query("delete from UserLoginHistoryEntity h where h.createdAt < :before")
    int deleteBefore(@Param("before") OffsetDateTime before);
}
