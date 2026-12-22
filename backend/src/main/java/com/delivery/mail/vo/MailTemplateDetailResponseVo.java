package com.delivery.mail.vo;

import java.time.OffsetDateTime;
import java.util.List;

/** 템플릿 상세. */
public record MailTemplateDetailResponseVo(String templateCode, String templateName, String subject, OffsetDateTime updatedAt,
        String bodyHtml, long version, List<MailVariableResponseVo> variables) {
}
