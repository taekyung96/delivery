package com.delivery.mail.entity;

/** 명단에서 빼는 이유. */
public enum ExcludeReason {
    INVALID_EMAIL("주소 형식이 틀려요"),
    MISSING_VALUE("필수 값이 없어요"),
    INVALID_VALUE("값이 길거나 줄바꿈이 있어요"),
    DUPLICATE_EMAIL("중복"),
    SUSPENDED("정지 계정");

    private final String label;

    ExcludeReason(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
