package com.delivery.review.vo;

import java.time.OffsetDateTime;

/**
 * 가게 화면의 리뷰 응답. 누구나 보므로 닉네임 말고 주문·회원 정보는 넣지 않는다.
 */
public record ReviewStoreResponseVo(Long reviewId, String userName, int rating, String content,
        String itemSummary, OffsetDateTime writtenAt) {
}
