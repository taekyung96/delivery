package com.delivery.mail.vo;

import java.util.List;

/** 캠페인 목록. 한 페이지 20건. */
public record MailCampaignListResponseVo(List<MailCampaignListRowVo> items, int page, int totalPages, long totalCount, MailCampaignCountsVo counts) {
}
