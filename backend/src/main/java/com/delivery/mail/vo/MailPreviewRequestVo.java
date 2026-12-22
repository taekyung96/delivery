package com.delivery.mail.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/** 미리보기·테스트 발송 요청. variables는 저장 전 치환문자 정의(캠페인용), values의 setupUrl은 쓰지 않는다. */
public record MailPreviewRequestVo(@NotNull @Size(max = 500) String subject, @NotNull @Size(max = 20000) String bodyHtml,
        Map<String, String> values, @Size(max = 20) List<@Valid MailVariableRequestVo> variables) {
}
