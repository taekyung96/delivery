package com.delivery.mail.repository;

import com.delivery.mail.entity.MailSendHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;

/**
 * 메일 발송 이력 저장.
 */
public interface MailSendHistoryRepository extends JpaRepository<MailSendHistoryEntity, Long> {

    long countBySuccessTrueAndSentAtAfter(OffsetDateTime after);

    /** 캠페인을 지울 때 이력은 남기고 연결만 끊는다. */
    @Modifying
    @Query("UPDATE MailSendHistoryEntity h SET h.mailCampaignId = null WHERE h.mailCampaignId = :campaignId")
    void detachCampaign(Long campaignId);
}
