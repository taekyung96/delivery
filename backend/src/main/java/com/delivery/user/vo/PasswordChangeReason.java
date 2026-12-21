package com.delivery.user.vo;

import java.time.OffsetDateTime;

/**
 * 로그인 직후 비밀번호 변경이 필요한 사유 (S2·S3). 둘 다 해당하면 INITIAL이 우선한다.
 */
public enum PasswordChangeReason {
    /** 운영자 초기 비밀번호 등 최초 로그인 시 변경 필수. */
    INITIAL,
    /** 비밀번호를 바꾼 지 90일이 지남. */
    EXPIRED;

    private static final int EXPIRY_DAYS = 90;

    /**
     * @param passwordChangeRequired tb_user.password_change_required_yn
     * @param passwordChangedAt      tb_user.password_changed_at — 없으면 만료로 본다
     * @param now                    기준 시각
     * @return 변경이 필요 없으면 null
     */
    public static PasswordChangeReason of(boolean passwordChangeRequired, OffsetDateTime passwordChangedAt,
                                           OffsetDateTime now) {
        if (passwordChangeRequired) {
            return INITIAL;
        }
        if (passwordChangedAt == null || passwordChangedAt.isBefore(now.minusDays(EXPIRY_DAYS))) {
            return EXPIRED;
        }
        return null;
    }
}
