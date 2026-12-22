package com.delivery.mail.service;

/** 보내는 중인 캠페인을 조금씩 발송한다. */
public interface MailCampaignDispatcher {

    /** 한 번 실행: 멈춘 사람 정리 → 최대 20명(또는 60초) 발송 → 끝난 캠페인 완료 처리. */
    void dispatch();
}
