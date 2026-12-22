package com.delivery.mail.vo;

import jakarta.validation.constraints.NotNull;

/** 보내기 요청. 화면이 보여 준 버전·인원수가 지금과 같아야 한다. */
public record MailCampaignSendRequestVo(@NotNull Long version, @NotNull Integer recipientCount) {
}
