package com.delivery.auth.vo;

import java.time.Duration;

/** 활동 알림 결과 — 새 Access 토큰과 화면이 쓸 기준 시간. */
public record AuthActivityResult(String accessToken, Duration accessTokenTtl, int idleMinutes) {

    @Override
    public String toString() {
        return "AuthActivityResult[idleMinutes=" + idleMinutes + "]";
    }
}
