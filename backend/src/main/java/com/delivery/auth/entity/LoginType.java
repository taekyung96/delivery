package com.delivery.auth.entity;

/**
 * 로그인 시도 방식. {@code tb_user_login_history.login_type} 값의 단일 출처.
 */
public enum LoginType {
    EMAIL,
    KAKAO,
    NAVER,
    GOOGLE
}
