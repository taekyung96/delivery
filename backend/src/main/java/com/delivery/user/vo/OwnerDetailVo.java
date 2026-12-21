package com.delivery.user.vo;

import java.time.OffsetDateTime;

/**
 * 사장님 상세(user 영역)만 담은 값. 가게·로그인 기록은 컨트롤러가 다른 도메인(store·auth) 결과를 더해
 * {@link OwnerDetailResponseVo}로 합친다.
 */
public record OwnerDetailVo(
        Long userId,
        String userName,
        String userEmail,
        OwnerStatus ownerStatus,
        OffsetDateTime createdAt,
        OffsetDateTime passwordChangedAt,
        OffsetDateTime lastLoginAt) {
}
