package com.delivery.store.vo;

import java.time.OffsetDateTime;

/** 운영자 화면에 넘기는 가게 정보. */
public record StoreAdminInfoVo(StoreDetailResponseVo store, Long ownerUserId, OffsetDateTime createdAt) {
}
