package com.delivery.member.entity;

/**
 * 회원 역할. 라벨은 /api/codes로 화면에 내려준다 (ADR 0005).
 */
public enum MemberRole {
    CUSTOMER("손님"),
    OWNER("사장님"),
    ADMIN("운영자");

    private final String label;

    MemberRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
