package com.delivery.user.vo;

import java.time.OffsetDateTime;

/**
 * 사장님 상세의 최근 로그인 기록 1건. IP는 가려서 내려준다 (D4).
 */
public record OwnerLoginAttemptResponseVo(
        OffsetDateTime loginAt,
        boolean success,
        String failureReason,
        String maskedIp) {
}
