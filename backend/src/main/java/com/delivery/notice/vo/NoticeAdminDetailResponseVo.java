package com.delivery.notice.vo;

import com.delivery.file.vo.AttachFileVo;
import com.delivery.notice.entity.NoticeAudience;
import com.delivery.notice.entity.NoticeType;

import java.time.OffsetDateTime;
import java.util.List;

/** 운영자 편집 화면의 공지. imageUrl은 사진이 없으면 null. */
public record NoticeAdminDetailResponseVo(Long noticeId, NoticeType noticeType, NoticeAudience noticeAudience,
        String noticeTitle, String bodyHtml, OffsetDateTime startsAt, OffsetDateTime endsAt, boolean popup,
        boolean important, String imageUrl, long version, List<AttachFileVo> files) {
}
