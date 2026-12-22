package com.delivery.mail.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 캠페인 만들기 요청. */
public record MailCampaignCreateRequestVo(@NotNull @Size(max = 100) String campaignName, @NotNull String templateCode) {
}
