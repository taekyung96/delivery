package com.delivery.user.vo;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 사장님 상세 조회 응답. 가게가 없으면 store는 null, recentLogins는 최근 10건이다.
 */
public record OwnerDetailResponseVo(
        Long userId,
        String userName,
        String userEmail,
        OwnerStatus ownerStatus,
        OffsetDateTime createdAt,
        OffsetDateTime passwordChangedAt,
        OffsetDateTime lastLoginAt,
        OwnerStoreSummaryVo store,
        List<OwnerLoginAttemptResponseVo> recentLogins) {
}
