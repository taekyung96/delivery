package com.delivery.mail.vo;

/** 치환까지 마친 미리보기. summary는 받은편지함 요약 줄. */
public record MailPreviewResponseVo(String fromName, String subject, String html, String summary) {
}
