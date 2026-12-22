package com.delivery.auth.vo;

import com.delivery.auth.entity.LoginType;
import com.delivery.user.entity.UserRole;

import java.time.OffsetDateTime;

/** 로그인 이력 조회 1행 (LoginHistoryMapper). 이메일은 암호문, IP는 원문이다. */
public record LoginHistoryRowVo(Long historyId, OffsetDateTime loginAt, String userName, String userEmailEnc,
        UserRole userRole, LoginType loginType, boolean success, String failureReason, String clientIp) {
}
