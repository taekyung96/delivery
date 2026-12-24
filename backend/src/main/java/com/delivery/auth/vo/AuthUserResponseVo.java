package com.delivery.auth.vo;

import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.PasswordChangeReason;
import com.delivery.user.vo.UserSummaryVo;

import java.time.OffsetDateTime;

/**
 * 로그인한 회원 정보 응답 (로그인·재발급·내 정보·비밀번호 변경).
 *
 * @param passwordChangeReason 지금 막아야 할 때만 있는 비밀번호 변경 사유 — EXPIRED·INITIAL·null (S2·S3)
 * @param passwordExpiresAt    비밀번호 만료 일시(안내용). 비밀번호가 없는 회원은 null
 */
public record AuthUserResponseVo(Long userId, String userName, UserRole userRole,
                                  PasswordChangeReason passwordChangeReason, OffsetDateTime passwordExpiresAt) {

    public static AuthUserResponseVo from(UserSummaryVo user) {
        return new AuthUserResponseVo(user.userId(), user.userName(), user.userRole(), user.passwordChangeReason(),
                user.passwordExpiresAt());
    }
}
