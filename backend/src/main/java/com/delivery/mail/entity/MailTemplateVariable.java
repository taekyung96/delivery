package com.delivery.mail.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import org.hibernate.type.YesNoConverter;

/** 캠페인용 템플릿의 치환문자 1개 (tb_mail_template_variable). */
@Embeddable
public record MailTemplateVariable(
        @Column(name = "variable_key", nullable = false) String variableKey,
        @Column(name = "variable_label", nullable = false) String variableLabel,
        @Column(name = "sample_value", nullable = false) String sampleValue,
        @Convert(converter = YesNoConverter.class) @Column(name = "required_yn", nullable = false) boolean required,
        @Column(name = "default_value") String defaultValue,
        @Column(name = "sort_order", nullable = false) int sortOrder) {
}
