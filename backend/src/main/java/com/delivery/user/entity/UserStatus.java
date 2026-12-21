package com.delivery.user.entity;

/**
 * 회원 계정 상태. 정지는 사장님 계정에만 적용한다 (A1).
 */
public enum UserStatus {
    ACTIVE("정상"),
    SUSPENDED("정지");

    private final String label;

    UserStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
