package com.delivery.user.vo;

/** 운영자 계정 1건. */
public record AdminAccountVo(Long userId, String userName, String email, Long roleId, boolean active) {
}
