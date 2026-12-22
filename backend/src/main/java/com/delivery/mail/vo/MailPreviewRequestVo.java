package com.delivery.mail.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** 미리보기·테스트 발송 요청. values의 setupUrl은 쓰지 않는다. */
public record MailPreviewRequestVo(@NotNull @Size(max = 500) String subject, @NotNull @Size(max = 20000) String bodyHtml,
        Map<String, String> values) {
}
