package com.delivery.mail.entity;

/** 받는 사람 상태. */
public enum RecipientStatus {
    READY("보냄 예정"),
    EXCLUDED("제외"),
    SENDING("보내는 중"),
    SENT("보냄"),
    FAILED("실패");

    private final String label;

    RecipientStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
