package com.delivery.mail.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 템플릿 저장 요청. templateName·variables는 캠페인용만 보낸다. */
public record MailTemplateUpdateRequestVo(@NotNull String subject, @NotNull @Size(max = 20000) String bodyHtml, @NotNull Long version,
        @Size(max = 100) String templateName, @Size(max = 20) List<@Valid MailVariableRequestVo> variables) {
}
