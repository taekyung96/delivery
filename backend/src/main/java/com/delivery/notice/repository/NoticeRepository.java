package com.delivery.notice.repository;

import com.delivery.notice.entity.NoticeAudience;
import com.delivery.notice.entity.NoticeEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NoticeRepository extends JpaRepository<NoticeEntity, Long> {

    Optional<NoticeEntity> findByNoticeIdAndUseTrue(Long noticeId);

    /** 시작한 공지(종료 포함), 시작이 최근인 순서. */
    @Query("""
            SELECT n FROM NoticeEntity n
            WHERE n.use = true AND n.noticeAudience IN :audiences AND n.startsAt <= :now
            ORDER BY n.startsAt DESC, n.noticeId DESC
            """)
    Page<NoticeEntity> findStarted(@Param("audiences") Collection<NoticeAudience> audiences,
            @Param("now") OffsetDateTime now, Pageable pageable);

    /** 게시 중이고 모달이 켜진 공지. 중요 공지 먼저, 그다음 시작이 최근인 순서. */
    @Query("""
            SELECT n FROM NoticeEntity n
            WHERE n.use = true AND n.popup = true AND n.noticeAudience IN :audiences
              AND n.startsAt <= :now AND n.endsAt > :now
            ORDER BY n.important DESC, n.startsAt DESC, n.noticeId DESC
            """)
    List<NoticeEntity> findPopups(@Param("audiences") Collection<NoticeAudience> audiences,
            @Param("now") OffsetDateTime now, Limit limit);
}
