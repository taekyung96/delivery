package com.delivery.adminrole.vo;

import com.delivery.user.vo.OwnerStatus;

import java.time.OffsetDateTime;

/** 운영자 1명. 이메일은 가린 값이고, editable은 내가 권한을 바꾸거나 정지할 수 있는지다. */
public record AdminStaffResponseVo(Long userId, String userName, String email, Long roleId, String roleName,
        OwnerStatus status, boolean otpConnected, OffsetDateTime lastLoginAt, boolean self, boolean editable) {
}
