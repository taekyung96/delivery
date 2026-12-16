package com.delivery.user.vo;

import com.delivery.user.entity.UserStatus;

import java.time.OffsetDateTime;

/**
 * 요청마다 조회하는 가벼운 인증 상태 — Access 토큰 즉시 무효화(A2)·계정 정지(A1) 판단에 쓴다.
 */
public record UserAuthStatusVo(OffsetDateTime credentialsChangedAt, UserStatus userStatus) {

    public boolean active() {
        return userStatus == UserStatus.ACTIVE;
    }
}
