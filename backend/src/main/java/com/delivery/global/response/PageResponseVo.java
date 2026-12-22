package com.delivery.global.response;

import java.util.List;

/**
 * 목록 한 페이지 응답. page는 0부터이고, counts는 상태 필터를 뺀 조건의 필터별 건수다.
 */
public record PageResponseVo<T, C>(List<T> items, int page, int totalPages, long totalCount, C counts) {

    /** 한 페이지 건수. */
    public static final int PAGE_SIZE = 20;

    public static <T, C> PageResponseVo<T, C> of(List<T> items, int page, long totalCount, C counts) {
        return new PageResponseVo<>(items, page, totalPages(totalCount, PAGE_SIZE), totalCount, counts);
    }

    public static int totalPages(long totalCount, int pageSize) {
        return (int) ((totalCount + pageSize - 1) / pageSize);
    }
}
