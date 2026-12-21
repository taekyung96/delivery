package com.delivery.user.vo;

/** 비밀번호 설정 링크를 재발송할 사장님 연락처. */
public record OwnerContactVo(Long userId, String userEmail, String userName) {
}
