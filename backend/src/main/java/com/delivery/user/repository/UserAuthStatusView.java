package com.delivery.user.repository;

import com.delivery.user.entity.UserStatus;

import java.time.OffsetDateTime;

/**
 * JWT 필터 등 요청마다 조회하는 가벼운 인증 상태 투영(projection) — 이메일 복호화 없이 두 컬럼만 읽는다 (A2).
 */
public interface UserAuthStatusView {

    OffsetDateTime getCredentialsChangedAt();

    UserStatus getUserStatus();
}
