package com.delivery.mail.service.impl;

import com.delivery.mail.entity.CampaignStatus;
import com.delivery.mail.entity.MailCampaignEntity;
import com.delivery.mail.entity.MailCampaignRecipientEntity;
import com.delivery.mail.entity.MailSendHistoryEntity;
import com.delivery.mail.entity.RecipientStatus;
import com.delivery.mail.repository.MailCampaignRecipientRepository;
import com.delivery.mail.repository.MailCampaignRepository;
import com.delivery.mail.repository.MailSendHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 발송 작업의 트랜잭션 단계. 메일 서버 호출은 이 단계들 사이(트랜잭션 밖)에서 한다.
 */
@Component
@RequiredArgsConstructor
class MailCampaignDispatchSteps {

    private static final int STALE_MINUTES = 10;

    private final MailCampaignRepository campaignRepository;
    private final MailCampaignRecipientRepository recipientRepository;
    private final MailSendHistoryRepository historyRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    /** 가져간 대기자 1명에게 보낼 완성된 메일. */
    record Outgoing(Long recipientId, String email, String subject, String html, String text) {
    }

    /** 대기자 1명을 SENDING으로 바꾼다. 없으면 빈 값. */
    @Transactional
    public Optional<Outgoing> claim() {
        return recipientRepository.lockNextReady().map(recipient -> {
            recipient.claim(OffsetDateTime.now(clock));
            MailCampaignEntity campaign = campaignRepository.findById(recipient.getMailCampaignId()).orElseThrow();
            Map<String, String> values = jsonMapper.readValue(recipient.getValuesJson(),
                    new TypeReference<Map<String, String>>() {
                    });
            return new Outgoing(recipient.getRecipientId(), recipient.getRecipientEmail(),
                    // 제목에 줄바꿈이 섞이면 메일 헤더가 깨진다
                    MailServiceImpl.render(campaign.getSubject(), values, false).replaceAll("\\R", " "),
                    MailServiceImpl.render(campaign.getBodyHtml(), values, true),
                    MailServiceImpl.render(campaign.getBodyText(), values, false));
        });
    }

    /** 결과와 발송 이력을 함께 저장한다. */
    @Transactional
    public void finish(Long recipientId, String failureReason) {
        // 이미 결과 확인 불가로 끝낸(그 뒤 지웠을 수 있는) 사람은 다시 기록하지 않는다
        recipientRepository.findById(recipientId)
                .filter(recipient -> recipient.getStatus() == RecipientStatus.SENDING)
                .ifPresent(recipient -> {
                    recipient.finish(failureReason, OffsetDateTime.now(clock));
                    record(recipient, failureReason);
                });
    }

    /** 오래 SENDING에 머문 사람은 결과를 알 수 없음으로 끝낸다. */
    @Transactional
    public void failStale() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        recipientRepository.findByStatusAndClaimedAtBefore(RecipientStatus.SENDING, now.minusMinutes(STALE_MINUTES))
                .forEach(recipient -> {
                    recipient.finish(MailCampaignRecipientEntity.FAILURE_REASON_UNKNOWN, now);
                    record(recipient, MailCampaignRecipientEntity.FAILURE_REASON_UNKNOWN);
                });
    }

    /** 대기·보내는 중인 사람이 없는 캠페인을 끝낸다. */
    @Transactional
    public void completeFinished() {
        for (Long id : campaignRepository.findIdsByStatus(CampaignStatus.SENDING)) {
            if (recipientRepository.countByMailCampaignIdAndStatusIn(id,
                    List.of(RecipientStatus.READY, RecipientStatus.SENDING)) == 0) {
                campaignRepository.findForUpdate(id)
                        .filter(c -> c.getStatus() == CampaignStatus.SENDING)
                        .ifPresent(c -> c.complete(OffsetDateTime.now(clock)));
            }
        }
    }

    private void record(MailCampaignRecipientEntity recipient, String failureReason) {
        MailCampaignEntity campaign = campaignRepository.findById(recipient.getMailCampaignId()).orElseThrow();
        historyRepository.save(MailSendHistoryEntity
                .of(campaign.getTemplateCode(), recipient.getUserId(), recipient.getRecipientEmail(), failureReason,
                        OffsetDateTime.now(clock), false)
                .forCampaign(campaign.getMailCampaignId(), campaign.getCampaignName(), recipient.getRecipientName(),
                        recipient.getRecipientEmailHash()));
    }
}
