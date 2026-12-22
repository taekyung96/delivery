package com.delivery.mail.vo;

/** 상태별 캠페인 수. 검색어만 반영한다. */
public record MailCampaignCountsVo(long all, long draft, long sending, long done) {
}
