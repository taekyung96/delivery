package com.delivery.user.vo;

import com.delivery.user.entity.UserStatus;

/**
 * 운영자 화면에 보여주는 사장님 계정 상태 (D1, ADR 0005). 서버가 계산해서 내려준다 — 화면마다 계산 규칙을
 * 두지 않는다.
 */
public enum OwnerStatus {
    ACTIVE("사용 중"),
    PENDING("비밀번호 설정 전"),
    SUSPENDED("정지");

    private final String label;

    OwnerStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * SUSPENDED면 정지, 아니고 비밀번호가 없으면(설정 링크를 아직 안 썼으면) 설정 전, 그 외 사용 중.
     */
    public static OwnerStatus of(UserStatus userStatus, boolean hasPassword) {
        if (userStatus == UserStatus.SUSPENDED) {
            return SUSPENDED;
        }
        return hasPassword ? ACTIVE : PENDING;
    }
}
