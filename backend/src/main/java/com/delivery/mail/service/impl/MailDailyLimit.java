package com.delivery.mail.service.impl;

import com.delivery.setting.service.SystemSettingService;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.mail.entity.RecipientStatus;
import com.delivery.mail.repository.MailCampaignRecipientRepository;
import com.delivery.mail.repository.MailCampaignRepository;
import com.delivery.mail.repository.MailSendHistoryRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 하루 발송 한도. 메일 서비스의 일일 제한에 걸려 비밀번호 설정 메일까지 막히지 않게 한다.
 */
@Component
class MailDailyLimit {

    private final MailSendHistoryRepository historyRepository;
    private final MailCampaignRepository campaignRepository;
    private final MailCampaignRecipientRepository recipientRepository;
    private final Clock clock;
    private final SystemSettingService systemSettingService;

    MailDailyLimit(MailSendHistoryRepository historyRepository, MailCampaignRepository campaignRepository,
                   MailCampaignRecipientRepository recipientRepository, Clock clock,
                   SystemSettingService systemSettingService) {
        this.historyRepository = historyRepository;
        this.campaignRepository = campaignRepository;
        this.recipientRepository = recipientRepository;
        this.clock = clock;
        this.systemSettingService = systemSettingService;
    }

    /** 대기 수를 늘리기 전에 부른다. 잠금은 트랜잭션이 끝날 때 풀린다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void require(long adding) {
        campaignRepository.lockDailyLimit();
        long used = historyRepository.countBySuccessTrueAndSentAtAfter(OffsetDateTime.now(clock).minusHours(24))
                + recipientRepository.countByStatusIn(List.of(RecipientStatus.READY, RecipientStatus.SENDING));
        // 작성 중 캠페인의 올린 명단(READY)은 아직 보내기 전이라 대기에서 뺀다
        used -= recipientRepository.countDraftReady();
        long left = Math.max(0, systemSettingService.getInt(SystemSettingKey.MAIL_DAILY_LIMIT) - used);
        if (adding > left) {
            throw new BusinessException(ErrorCode.MAIL_DAILY_LIMIT, "지금은 " + left + "명까지 보낼 수 있어요");
        }
    }
}
