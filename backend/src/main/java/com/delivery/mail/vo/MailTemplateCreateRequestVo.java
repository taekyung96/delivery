package com.delivery.mail.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 캠페인용 템플릿 만들기 요청. */
public record MailTemplateCreateRequestVo(@NotNull @Size(max = 100) String templateName, @NotNull String subject,
        @NotNull @Size(max = 20000) String bodyHtml, @NotNull @Size(max = 20) List<@Valid MailVariableRequestVo> variables) {
}
