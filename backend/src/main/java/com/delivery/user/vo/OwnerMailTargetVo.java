package com.delivery.user.vo;

/** 메일 캠페인에 넘기는 사장님 1명. storeName은 가게가 없으면 null. */
public record OwnerMailTargetVo(Long userId, String userName, String userEmail, String storeName) {
}
