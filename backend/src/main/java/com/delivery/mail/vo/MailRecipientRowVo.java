package com.delivery.mail.vo;

import java.time.OffsetDateTime;

/** 받는 사람 조회 1행. 이메일·값은 암호문 그대로다. */
public record MailRecipientRowVo(Long recipientId, int rowNo, String recipientName, String recipientEmailEnc, String valuesEnc,
        String status, String excludeReason, String excludeVariableKey, String failureReason, OffsetDateTime sentAt) {
}
