package com.delivery.store.vo;

import com.delivery.store.entity.StoreEntity;

import java.util.List;

/**
 * 가게 상세 응답. {@code imageUrl}은 {@code GET /api/files/{id}} 경로 또는 사진이 없으면 null.
 * {@code categoryCodes}는 코드 이름순이며, 화면 표시 순서는 코드 목록 API의 순서를 따른다.
 */
public record StoreDetailResponseVo(
        Long storeId,
        String storeName,
        List<String> categoryCodes,
        long minOrderAmount,
        long deliveryFee,
        boolean open,
        String imageUrl) {

    private static final String FILE_URL_PREFIX = "/api/files/";

    public static StoreDetailResponseVo of(StoreEntity store, Long activeImageFileId) {
        String imageUrl = activeImageFileId == null ? null : FILE_URL_PREFIX + activeImageFileId;
        return new StoreDetailResponseVo(store.getStoreId(), store.getStoreName(),
                store.getCategoryCodes().stream().sorted().toList(),
                store.getMinOrderAmount(), store.getDeliveryFee(), store.isOpen(), imageUrl);
    }
}
