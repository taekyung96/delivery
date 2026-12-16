package com.delivery.user.vo;

import com.delivery.user.entity.UserRole;

/**
 * 다른 도메인에 넘기는 회원 요약 정보.
 */
public record UserSummaryVo(Long userId, String userName, UserRole userRole) {
}
