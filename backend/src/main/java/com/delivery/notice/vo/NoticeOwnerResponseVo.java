package com.delivery.notice.vo;

import com.delivery.notice.entity.NoticeType;

import java.time.OffsetDateTime;

/** 사장님에게 보여 주는 공지. ended면 게시 기간이 끝난 것이다. */
public record NoticeOwnerResponseVo(Long noticeId, NoticeType noticeType, String noticeTitle, String bodyHtml,
        OffsetDateTime startsAt, boolean important, boolean ended, String imageUrl) {
}
