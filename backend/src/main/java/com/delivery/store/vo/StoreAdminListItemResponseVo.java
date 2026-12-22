package com.delivery.store.vo;

import java.time.OffsetDateTime;
import java.util.List;

/** 운영자 가게 목록 1건. */
public record StoreAdminListItemResponseVo(Long storeId, String storeName, List<String> categoryCodes,
        Long ownerUserId, String ownerName, boolean open, long menuCount, OffsetDateTime createdAt) {
}
