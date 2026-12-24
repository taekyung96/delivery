package com.delivery.auth.jwt;

/**
 * 비밀번호만 통과한 상태. 로그인이 아니다.
 *
 * @param recovery 복구 코드로 통과했는지
 * @param stamp    발급 때의 계정 상태 값 — 비밀번호 변경·인증 앱 재연결 뒤에는 달라진다
 */
public record OtpPending(Long userId, boolean recovery, String stamp) {
}
