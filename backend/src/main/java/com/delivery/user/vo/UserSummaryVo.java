package com.delivery.user.vo;

import com.delivery.user.entity.UserRole;

import java.time.OffsetDateTime;

/**
 * 다른 도메인에 넘기는 회원 요약 정보.
 *
 * @param passwordChangeReason 로그인 직후 비밀번호 변경이 필요한 사유 — 필요 없으면 null (S2·S3)
 * @param passwordExpiresAt    비밀번호 만료 일시 — 비밀번호가 없으면 null
 */
public record UserSummaryVo(Long userId, String userName, UserRole userRole,
                             PasswordChangeReason passwordChangeReason, OffsetDateTime passwordExpiresAt) {

    /** 변경 사유를 지금 세션을 막아야 할 때만 남긴다. 처음 받은 비밀번호가 아니면 만료다. */
    public UserSummaryVo blockingOnly(boolean required) {
        PasswordChangeReason reason = !required ? null
                : passwordChangeReason == PasswordChangeReason.INITIAL ? PasswordChangeReason.INITIAL
                : PasswordChangeReason.EXPIRED;
        return new UserSummaryVo(userId, userName, userRole, reason, passwordExpiresAt);
    }
}
