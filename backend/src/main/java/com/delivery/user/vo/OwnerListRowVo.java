package com.delivery.user.vo;

import com.delivery.user.entity.UserStatus;

import java.time.OffsetDateTime;

/**
 * 사장님 목록 조회 결과 1행 (UserAdminMapper, D5). 이메일은 암호문 그대로 담아 서비스에서 복호화·가린다
 * (매퍼는 조회만 한다).
 */
public record OwnerListRowVo(
        Long userId,
        String userName,
        String userEmailEnc,
        String storeName,
        UserStatus userStatus,
        boolean hasPassword,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt) {
}
