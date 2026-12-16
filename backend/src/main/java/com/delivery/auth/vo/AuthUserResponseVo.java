package com.delivery.auth.vo;

import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.PasswordChangeReason;
import com.delivery.user.vo.UserSummaryVo;

/**
 * 로그인한 회원 정보 응답 (로그인·재발급·내 정보·비밀번호 변경).
 *
 * @param passwordChangeReason 로그인 직후 비밀번호 변경이 필요한 사유 — EXPIRED·INITIAL·null (S2·S3)
 */
public record AuthUserResponseVo(Long userId, String userName, UserRole userRole,
                                  PasswordChangeReason passwordChangeReason) {

    public static AuthUserResponseVo from(UserSummaryVo user) {
        return new AuthUserResponseVo(user.userId(), user.userName(), user.userRole(), user.passwordChangeReason());
    }
}
