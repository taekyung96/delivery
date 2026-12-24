package com.delivery.notice.vo;

import com.delivery.file.vo.AttachFileVo;
import com.delivery.notice.entity.NoticeType;

import java.time.OffsetDateTime;
import java.util.List;

/** 사장님에게 보여 주는 공지. ended면 게시 기간이 끝난 것이다. unread는 끝나지 않았고 아직 읽지 않은 것. */
public record NoticeOwnerResponseVo(Long noticeId, NoticeType noticeType, String noticeTitle, String bodyHtml,
        OffsetDateTime startsAt, boolean important, boolean ended, String imageUrl, boolean unread,
        List<AttachFileVo> files) {
}
