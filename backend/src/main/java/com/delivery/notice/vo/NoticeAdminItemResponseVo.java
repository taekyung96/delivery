package com.delivery.notice.vo;

import com.delivery.notice.entity.NoticeAudience;
import com.delivery.notice.entity.NoticeStatus;
import com.delivery.notice.entity.NoticeType;

import java.time.OffsetDateTime;

public record NoticeAdminItemResponseVo(Long noticeId, NoticeType noticeType, NoticeAudience noticeAudience,
        String noticeTitle, OffsetDateTime startsAt, OffsetDateTime endsAt, boolean important, NoticeStatus status,
        String authorName) {
}
