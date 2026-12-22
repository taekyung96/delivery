package com.delivery.mail.vo;

import java.time.OffsetDateTime;

/** 발송 이력 1건. 이메일은 가려서 준다. */
public record MailHistoryItemResponseVo(Long historyId, OffsetDateTime sentAt, String templateName, String campaignName, String userName,
        String maskedEmail, boolean success, String failureReason, boolean test) {
}
