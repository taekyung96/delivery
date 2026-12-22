package com.delivery.mail.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 템플릿 저장 요청. 제목·본문 내용 검사는 서비스가 정화 뒤에 한다. */
public record MailTemplateUpdateRequestVo(@NotNull String subject, @NotNull @Size(max = 20000) String bodyHtml, @NotNull Long version) {
}
