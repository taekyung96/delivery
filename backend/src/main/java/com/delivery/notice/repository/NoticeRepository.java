package com.delivery.notice.repository;

import com.delivery.notice.entity.NoticeAudience;
import com.delivery.notice.entity.NoticeEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NoticeRepository extends JpaRepository<NoticeEntity, Long> {

    /** 사장님이 볼 수 있는 공지 조건. 목록·모달·내려받기·읽음이 함께 쓴다. */
    String VISIBLE = " n.use = true AND n.noticeAudience IN :audiences AND n.startsAt <= :now ";
    /** 볼 수 있고 게시가 끝나지 않았으며 이 회원이 읽지 않은 공지 조건. */
    String UNREAD = VISIBLE + "AND n.endsAt > :now AND NOT EXISTS "
            + "(SELECT r FROM NoticeReadEntity r WHERE r.noticeId = n.noticeId AND r.userId = :userId) ";

    Optional<NoticeEntity> findByNoticeIdAndUseTrue(Long noticeId);

    /** 시작한 공지(종료 포함), 시작이 최근인 순서. */
    @Query("SELECT n FROM NoticeEntity n WHERE" + VISIBLE + "ORDER BY n.startsAt DESC, n.noticeId DESC")
    Page<NoticeEntity> findStarted(@Param("audiences") Collection<NoticeAudience> audiences,
            @Param("now") OffsetDateTime now, Pageable pageable);

    /** 게시 중이고 모달이 켜진 공지. 중요 공지 먼저, 그다음 시작이 최근인 순서. */
    @Query("SELECT n FROM NoticeEntity n WHERE" + VISIBLE + "AND n.popup = true AND n.endsAt > :now "
            + "ORDER BY n.important DESC, n.startsAt DESC, n.noticeId DESC")
    List<NoticeEntity> findPopups(@Param("audiences") Collection<NoticeAudience> audiences,
            @Param("now") OffsetDateTime now, Limit limit);

    @Query("SELECT n FROM NoticeEntity n WHERE" + VISIBLE + "AND n.noticeId = :noticeId")
    Optional<NoticeEntity> findVisible(@Param("noticeId") Long noticeId,
            @Param("audiences") Collection<NoticeAudience> audiences, @Param("now") OffsetDateTime now);

    @Query("SELECT COUNT(n) FROM NoticeEntity n WHERE" + UNREAD)
    long countUnread(@Param("userId") Long userId, @Param("audiences") Collection<NoticeAudience> audiences,
            @Param("now") OffsetDateTime now);

    @Query("SELECT n.noticeId FROM NoticeEntity n WHERE" + UNREAD)
    List<Long> findUnreadIds(@Param("userId") Long userId, @Param("audiences") Collection<NoticeAudience> audiences,
            @Param("now") OffsetDateTime now);

    /** 주어진 공지 중 안 읽은 것. */
    @Query("SELECT n.noticeId FROM NoticeEntity n WHERE" + UNREAD + "AND n.noticeId IN :noticeIds")
    List<Long> findUnreadIdsIn(@Param("noticeIds") Collection<Long> noticeIds, @Param("userId") Long userId,
            @Param("audiences") Collection<NoticeAudience> audiences, @Param("now") OffsetDateTime now);

    /** 이미 읽은 공지는 그대로 둔다. 볼 수 있는지는 부르는 쪽이 먼저 확인한다. */
    @Modifying
    @Query(value = "INSERT INTO tb_notice_read (notice_id, user_id) "
            + "SELECT notice_id, :userId FROM tb_notice WHERE notice_id IN (:noticeIds) "
            + "ON CONFLICT (notice_id, user_id) DO NOTHING", nativeQuery = true)
    void markRead(@Param("noticeIds") Collection<Long> noticeIds, @Param("userId") Long userId);

    /** 첨부 묶음을 만들 때 쓰는 잠금 조회. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM NoticeEntity n WHERE n.noticeId = :noticeId AND n.use = true")
    Optional<NoticeEntity> findForUpdate(@Param("noticeId") Long noticeId);
}
