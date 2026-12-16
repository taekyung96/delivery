package com.delivery.auth.vo;

import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.UserSummaryVo;

/**
 * 로그인한 회원 정보 응답 (로그인·재발급·내 정보).
 */
public record AuthUserResponseVo(Long userId, String userName, UserRole userRole) {

    public static AuthUserResponseVo from(UserSummaryVo user) {
        return new AuthUserResponseVo(user.userId(), user.userName(), user.userRole());
    }
}
