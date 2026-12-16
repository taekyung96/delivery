package com.delivery.auth.vo;

import java.time.OffsetDateTime;

/** 비밀번호 설정 링크 확인 응답. */
public record AuthPasswordSetupInfoResponseVo(String userName, OffsetDateTime expiresAt) {
}
