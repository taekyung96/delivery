package com.delivery.mail.vo;

import java.time.OffsetDateTime;

/** 캠페인 목록 1행. */
public record MailCampaignListRowVo(Long campaignId, String campaignName, String status, String recipientSource, String ownerFilter,
        long totalCount, long sentCount, long failedCount, OffsetDateTime startedAt) {
}
