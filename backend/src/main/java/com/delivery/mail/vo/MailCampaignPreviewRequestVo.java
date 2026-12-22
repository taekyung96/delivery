package com.delivery.mail.vo;

import jakarta.validation.constraints.Size;
import java.util.Map;

/** 캠페인 미리보기 요청. 비운 항목은 저장된 내용을 쓴다. */
public record MailCampaignPreviewRequestVo(@Size(max = 200) String subject, @Size(max = 20000) String bodyHtml, Map<String, String> commonValues) {
}
