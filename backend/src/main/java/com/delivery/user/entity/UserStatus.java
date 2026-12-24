package com.delivery.user.entity;

/**
 * 회원 계정 상태. 정지는 사장님·운영자, 탈퇴는 손님에게만 적용한다 (A1, ADR 0047).
 */
public enum UserStatus {
    ACTIVE("정상"),
    SUSPENDED("정지"),
    WITHDRAWN("탈퇴");

    private final String label;

    UserStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
