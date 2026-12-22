package com.delivery.notice.mapper;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.notice.entity.NoticeStatus;
import com.delivery.notice.vo.NoticeAdminRowVo;
import com.delivery.notice.vo.NoticeCountsVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

/** 운영자 공지 목록 조회. 조회 전용. */
@Mapper
public interface NoticeMapper {

    /** 게시 중 → 예정 → 종료, 그 안에서 시작이 최근인 순서. status가 null이면 전체. */
    List<NoticeAdminRowVo> findNotices(@Param("scope") AdminScope scope, @Param("status") NoticeStatus status, @Param("now") OffsetDateTime now,
            @Param("offset") long offset, @Param("limit") int limit);

    NoticeCountsVo countByStatus(@Param("now") OffsetDateTime now);
}
