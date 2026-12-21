package com.delivery.store.vo;

import com.delivery.store.entity.StoreEntity;

/**
 * 가게 상세 응답. {@code imageUrl}은 {@code GET /api/files/{id}} 경로 또는 사진이 없으면 null.
 */
public record StoreDetailResponseVo(
        Long storeId,
        String storeName,
        String categoryCode,
        long minOrderAmount,
        long deliveryFee,
        boolean open,
        String imageUrl) {

    private static final String FILE_URL_PREFIX = "/api/files/";

    public static StoreDetailResponseVo of(StoreEntity store, Long activeImageFileId) {
        String imageUrl = activeImageFileId == null ? null : FILE_URL_PREFIX + activeImageFileId;
        return new StoreDetailResponseVo(store.getStoreId(), store.getStoreName(), store.getCategoryCode(),
                store.getMinOrderAmount(), store.getDeliveryFee(), store.isOpen(), imageUrl);
    }
}
