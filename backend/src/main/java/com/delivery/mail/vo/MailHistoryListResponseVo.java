package com.delivery.mail.vo;

import java.util.List;

/** 발송 이력 목록. page는 0부터, 한 페이지는 20건. */
public record MailHistoryListResponseVo(List<MailHistoryItemResponseVo> items, int page, int totalPages, long totalCount,
        MailHistoryCountsVo counts) {
}
