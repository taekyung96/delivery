package com.delivery.mail.vo;

import java.time.OffsetDateTime;
import java.util.List;

/** 템플릿 목록 1건. */
public record MailTemplateSummaryResponseVo(String templateCode, String templateName, String subject, OffsetDateTime updatedAt, String type,
        List<String> variableLabels) {
}
