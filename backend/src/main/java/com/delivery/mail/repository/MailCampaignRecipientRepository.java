package com.delivery.mail.repository;

import com.delivery.mail.entity.MailCampaignRecipientEntity;
import com.delivery.mail.entity.RecipientStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MailCampaignRecipientRepository extends JpaRepository<MailCampaignRecipientEntity, Long> {

    long countByMailCampaignIdAndStatus(Long mailCampaignId, RecipientStatus status);

    long countByMailCampaignIdAndStatusIn(Long mailCampaignId, Collection<RecipientStatus> statuses);

    long countByStatusIn(Collection<RecipientStatus> statuses);

    /** 아직 보내기를 누르지 않은 캠페인의 올린 명단 수. */
    @Query("""
            SELECT COUNT(r) FROM MailCampaignRecipientEntity r, MailCampaignEntity c
            WHERE r.mailCampaignId = c.mailCampaignId
              AND c.status = com.delivery.mail.entity.CampaignStatus.DRAFT
              AND r.status = com.delivery.mail.entity.RecipientStatus.READY
            """)
    long countDraftReady();

    Optional<MailCampaignRecipientEntity> findFirstByMailCampaignIdAndStatusNotOrderByRowNo(Long mailCampaignId,
                                                                                            RecipientStatus status);

    List<MailCampaignRecipientEntity> findByMailCampaignIdAndStatusOrderByRowNo(Long mailCampaignId,
                                                                                RecipientStatus status);

    List<MailCampaignRecipientEntity> findByStatusAndClaimedAtBefore(RecipientStatus status, OffsetDateTime before);

    /** 보내는 중인 캠페인의 대기자 1명을 잠근다. 다른 작업이 잡은 행은 건너뛴다. */
    @Query(value = """
            SELECT r.* FROM tb_mail_campaign_recipient r
            JOIN tb_mail_campaign c ON c.mail_campaign_id = r.mail_campaign_id
            WHERE r.recipient_status = 'READY' AND c.campaign_status = 'SENDING'
            ORDER BY r.mail_campaign_recipient_id
            LIMIT 1
            FOR UPDATE OF r SKIP LOCKED
            """, nativeQuery = true)
    Optional<MailCampaignRecipientEntity> lockNextReady();

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("DELETE FROM MailCampaignRecipientEntity r WHERE r.mailCampaignId = :campaignId")
    void deleteByCampaign(Long campaignId);
}
