package com.delivery.mail.vo;

import java.time.OffsetDateTime;

/** 발송 이력 조회 1행 (MailAdminMapper). 이메일은 암호문 그대로다. */
public record MailHistoryRowVo(Long historyId, OffsetDateTime sentAt, String templateName, String campaignName, String userName,
        String recipientEmailEnc, boolean success, String failureReason, boolean test) {
}
