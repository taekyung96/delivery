package com.delivery.user.vo;

import java.util.List;

/**
 * 사장님 목록 조회 응답 (D6). page는 0부터, 한 페이지는 20명이다.
 */
public record OwnerListResponseVo(
        List<OwnerListItemResponseVo> items,
        int page,
        int totalPages,
        long totalCount,
        OwnerStatusCountsVo counts) {
}
