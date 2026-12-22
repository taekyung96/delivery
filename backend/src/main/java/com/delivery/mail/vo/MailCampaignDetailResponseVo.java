package com.delivery.mail.vo;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** 캠페인 상세. readyCount는 작성 중이면 보낼 수 있는 인원, 그 뒤에는 보낸 대상 인원. */
public record MailCampaignDetailResponseVo(Long campaignId, String campaignName, String templateCode, String templateName, String status, long version,
        String subject, String bodyHtml, List<MailVariableResponseVo> variables, String recipientSource,
        String ownerFilter, Map<String, String> commonValues, String uploadFileName, long uploadedCount,
        long readyCount, long excludedCount, long sentCount, long failedCount, long waitingCount,
        long resendableCount, OffsetDateTime startedAt) {
}
