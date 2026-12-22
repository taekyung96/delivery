package com.delivery.mail.service;

import com.delivery.mail.vo.MailCampaignCreateRequestVo;
import com.delivery.mail.vo.MailCampaignDetailResponseVo;
import com.delivery.mail.vo.MailCampaignListResponseVo;
import com.delivery.mail.vo.MailCampaignPreviewRequestVo;
import com.delivery.mail.vo.MailCampaignSendRequestVo;
import com.delivery.mail.vo.MailCampaignUpdateRequestVo;
import com.delivery.mail.vo.MailPreviewResponseVo;
import com.delivery.mail.vo.MailRecipientListResponseVo;

/**
 * 메일 캠페인 작성·명단·보내기·삭제. 상태를 바꾸는 작업은 캠페인 행을 잠그고 한다.
 */
public interface MailCampaignService {

    MailCampaignListResponseVo list(String status, String q, int page);

    MailCampaignDetailResponseVo create(MailCampaignCreateRequestVo request, Long adminUserId);

    MailCampaignDetailResponseVo get(Long campaignId);

    /** 작성 중만. 버전이 다르면 MAIL_CAMPAIGN_CHANGED. */
    MailCampaignDetailResponseVo update(Long campaignId, MailCampaignUpdateRequestVo request);

    MailPreviewResponseVo preview(Long campaignId, MailCampaignPreviewRequestVo request);

    /** 기존 명단을 통째로 바꾼다. */
    MailCampaignDetailResponseVo upload(Long campaignId, String fileName, byte[] content);

    MailRecipientListResponseVo recipients(Long campaignId, String status, String q, int page);

    /** 확인이 필요한 줄만 담은 엑셀. */
    byte[] excludedFile(Long campaignId);

    MailCampaignDetailResponseVo send(Long campaignId, MailCampaignSendRequestVo request);

    MailCampaignDetailResponseVo resendFailed(Long campaignId);

    /** 받는 사람과 캠페인을 지운다. 발송 이력은 남긴다. */
    void delete(Long campaignId);
}
