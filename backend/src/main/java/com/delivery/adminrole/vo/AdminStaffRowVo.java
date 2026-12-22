package com.delivery.adminrole.vo;

import com.delivery.user.entity.UserStatus;

import java.time.OffsetDateTime;

public record AdminStaffRowVo(Long userId, String userName, String userEmailEnc, Long roleId, String roleName,
        int roleLevel, UserStatus userStatus, boolean hasPassword, boolean otpConnected,
        OffsetDateTime lastLoginAt) {
}
