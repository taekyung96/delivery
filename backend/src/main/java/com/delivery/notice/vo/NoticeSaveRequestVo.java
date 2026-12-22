package com.delivery.notice.vo;

import com.delivery.notice.entity.NoticeAudience;
import com.delivery.notice.entity.NoticeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/** 공지 등록·수정 요청. version은 수정할 때만 쓴다. */
public record NoticeSaveRequestVo(
        @NotNull NoticeType noticeType,
        @NotNull NoticeAudience noticeAudience,
        @NotBlank @Size(max = 100) String noticeTitle,
        @NotBlank @Size(max = 20000) String bodyHtml,
        @NotNull OffsetDateTime startsAt,
        @NotNull OffsetDateTime endsAt,
        boolean popup,
        boolean important,
        Long version) {
}
