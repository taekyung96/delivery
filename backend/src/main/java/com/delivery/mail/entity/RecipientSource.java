package com.delivery.mail.entity;

/** 받는 사람 출처. */
public enum RecipientSource {
    OWNER("사장님 회원"),
    UPLOAD("명단 올리기");

    private final String label;

    RecipientSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
