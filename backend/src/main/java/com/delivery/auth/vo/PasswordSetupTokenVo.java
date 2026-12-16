package com.delivery.auth.vo;

import java.time.OffsetDateTime;

/** 새로 발급한 비밀번호 설정 토큰. 원문은 메일 링크에만 담고 저장하지 않는다. */
public record PasswordSetupTokenVo(String rawToken, OffsetDateTime expiresAt) {
}
