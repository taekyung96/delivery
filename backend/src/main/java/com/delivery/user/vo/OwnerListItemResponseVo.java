package com.delivery.user.vo;

import java.time.OffsetDateTime;

/**
 * 사장님 목록 1건. 이메일은 가려서 내려준다 (D3) — 원문은 상세 API에서만 준다.
 */
public record OwnerListItemResponseVo(
        Long userId,
        String userName,
        String maskedEmail,
        String storeName,
        OwnerStatus ownerStatus,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt) {
}
