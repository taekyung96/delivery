package com.delivery.store.vo;

import java.time.OffsetDateTime;

/** 운영자 가게 목록 조회 1행 (StoreMapper). categoryCodes는 쉼표로 이은 코드다. */
public record StoreAdminListRowVo(Long storeId, String storeName, String categoryCodes, Long ownerUserId,
        String ownerName, boolean open, long menuCount, OffsetDateTime createdAt) {
}
