package com.delivery.notice.entity;

import java.time.OffsetDateTime;

/** 게시 상태. 저장하지 않고 게시 기간으로 정한다. */
public enum NoticeStatus {
    SCHEDULED, ACTIVE, ENDED;

    /** 시작 시각은 포함하고 끝 시각은 제외한다. */
    public static NoticeStatus of(OffsetDateTime startsAt, OffsetDateTime endsAt, OffsetDateTime now) {
        if (now.isBefore(startsAt)) {
            return SCHEDULED;
        }
        return now.isBefore(endsAt) ? ACTIVE : ENDED;
    }
}
