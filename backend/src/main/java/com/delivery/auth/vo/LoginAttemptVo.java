package com.delivery.auth.vo;

import java.time.OffsetDateTime;

/**
 * 로그인 시도 이력 1건(원문 IP). 운영자 상세 화면에 보여줄 가림(MaskingUtils)은 호출하는 쪽이 한다.
 */
public record LoginAttemptVo(OffsetDateTime loginAt, boolean success, String failureReason, String clientIp) {
}
