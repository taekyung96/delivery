package com.delivery.mail.vo;

import java.time.OffsetDateTime;
import java.util.Map;

/** 받는 사람 1명. email은 가리되 형식이 틀린 주소는 고칠 수 있게 그대로 준다. */
public record MailRecipientItemResponseVo(Long recipientId, int rowNo, String name, String email, Map<String, String> values, String status,
        String excludeReason, String excludeLabel, String excludeVariableKey, String failureReason,
        OffsetDateTime sentAt) {
}
