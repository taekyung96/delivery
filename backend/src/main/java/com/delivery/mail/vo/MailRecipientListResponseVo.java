package com.delivery.mail.vo;

import java.util.List;

/** 받는 사람 목록. 확인이 필요한 줄이 먼저다. */
public record MailRecipientListResponseVo(List<MailRecipientItemResponseVo> items, int page, int totalPages, long totalCount,
        MailRecipientCountsVo counts) {
}
