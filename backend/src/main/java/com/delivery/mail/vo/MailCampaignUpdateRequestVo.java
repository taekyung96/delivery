package com.delivery.mail.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

/** 작성 중 캠페인 저장 요청. templateCode가 바뀌면 subject·bodyHtml은 버리고 새 템플릿 내용을 복사한다. */
public record MailCampaignUpdateRequestVo(@NotNull @Size(max = 100) String campaignName, @NotNull String templateCode,
        @NotNull @Size(max = 200) String subject, @NotNull @Size(max = 20000) String bodyHtml, String recipientSource,
        String ownerFilter, Map<String, String> commonValues, @NotNull Long version) {
}
