package com.delivery.mail.vo;

/** 상태별 받는 사람 수. */
public record MailRecipientCountsVo(long all, long excluded, long ready, long sent, long failed) {
}
