package com.delivery.auth.vo;

import com.delivery.auth.entity.LoginType;
import com.delivery.user.entity.UserRole;

import java.time.OffsetDateTime;

/** 운영자 로그인 이력 1건. 가입하지 않은 이메일이면 이름·이메일·역할이 null이다. */
public record LoginHistoryItemResponseVo(Long historyId, OffsetDateTime loginAt, String userName, String maskedEmail,
        UserRole userRole, LoginType loginType, boolean success, String failureReason, String maskedIp) {
}
