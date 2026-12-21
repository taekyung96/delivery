package com.delivery.auth.vo;

/** 비밀번호 설정 완료 응답. 로그인시키지 않으므로 토큰은 담지 않는다. */
public record AuthPasswordSetupResponseVo(String userName) {
}
