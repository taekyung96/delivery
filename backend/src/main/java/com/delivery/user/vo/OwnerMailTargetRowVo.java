package com.delivery.user.vo;

/** 메일을 보낼 사장님 조회 1행. 이메일은 암호문 그대로다. */
public record OwnerMailTargetRowVo(Long userId, String userName, String userEmailEnc, String storeName) {
}
