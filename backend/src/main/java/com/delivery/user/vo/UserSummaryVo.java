package com.delivery.user.vo;

import com.delivery.user.entity.UserRole;

/**
 * 다른 도메인에 넘기는 회원 요약 정보.
 *
 * @param passwordChangeReason 로그인 직후 비밀번호 변경이 필요한 사유 — 필요 없으면 null (S2·S3)
 */
public record UserSummaryVo(Long userId, String userName, UserRole userRole,
                             PasswordChangeReason passwordChangeReason) {
}
