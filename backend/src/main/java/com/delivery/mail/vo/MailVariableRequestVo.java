package com.delivery.mail.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 운영자가 정한 치환문자 1개. 기본 제공(이름)은 보내지 않는다. */
public record MailVariableRequestVo(@NotNull @Size(max = 40) String key, @NotNull @Size(max = 30) String label, @Size(max = 100) String sample,
        boolean required, @Size(max = 100) String defaultValue) {
}
