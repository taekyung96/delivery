package com.delivery.mail.vo;

import java.time.OffsetDateTime;
import java.util.List;

/** 템플릿 상세. nextVariableNo는 새 치환문자에 붙일 번호. */
public record MailTemplateDetailResponseVo(String templateCode, String templateName, String subject, OffsetDateTime updatedAt, String type,
        String bodyHtml, long version, List<MailVariableResponseVo> variables, int nextVariableNo) {
}
