package com.delivery.notice.entity;

import java.io.Serializable;

/** {@link NoticeReadEntity}의 복합 키. */
public record NoticeReadId(Long noticeId, Long userId) implements Serializable {
}
