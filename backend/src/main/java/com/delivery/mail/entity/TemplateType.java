package com.delivery.mail.entity;

/** 템플릿 구분. */
public enum TemplateType {
    SYSTEM("자동 발송"),
    CAMPAIGN("캠페인용");

    private final String label;

    TemplateType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
