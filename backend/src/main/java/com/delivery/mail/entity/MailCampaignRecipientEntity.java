package com.delivery.mail.entity;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/** 캠페인 받는 사람 1명(명단 한 줄). */
@Entity
@Table(name = "tb_mail_campaign_recipient")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MailCampaignRecipientEntity extends BaseTimeEntity {

    /** 보내던 중 멈춰 결과를 알 수 없는 경우. 다시 보내지 않는다. */
    public static final String FAILURE_REASON_UNKNOWN = "UNKNOWN_RESULT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mail_campaign_recipient_id")
    private Long recipientId;

    @Column(name = "mail_campaign_id", nullable = false)
    private Long mailCampaignId;

    @Column(name = "row_no", nullable = false)
    private int rowNo;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "recipient_name", length = 50)
    private String recipientName;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "recipient_email_enc", nullable = false)
    private String recipientEmail;

    @Column(name = "recipient_email_hash", nullable = false, length = 64)
    private String recipientEmailHash;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "values_enc", nullable = false)
    private String valuesJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "recipient_status", nullable = false, length = 20)
    private RecipientStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "exclude_reason", length = 30)
    private ExcludeReason excludeReason;

    @Column(name = "exclude_variable_key", length = 40)
    private String excludeVariableKey;

    @Column(name = "failure_reason", length = 100)
    private String failureReason;

    @Column(name = "claimed_at")
    private OffsetDateTime claimedAt;

    @Column(name = "sent_at")
    private OffsetDateTime sentAt;

    @Builder
    private MailCampaignRecipientEntity(Long mailCampaignId, int rowNo, Long userId, String recipientName,
                                         String recipientEmail, String recipientEmailHash, String valuesJson,
                                         ExcludeReason excludeReason, String excludeVariableKey) {
        this.mailCampaignId = mailCampaignId;
        this.rowNo = rowNo;
        this.userId = userId;
        this.recipientName = recipientName;
        this.recipientEmail = recipientEmail;
        this.recipientEmailHash = recipientEmailHash;
        this.valuesJson = valuesJson;
        this.excludeReason = excludeReason;
        this.excludeVariableKey = excludeVariableKey;
        this.status = excludeReason == null ? RecipientStatus.READY : RecipientStatus.EXCLUDED;
    }

    public void claim(OffsetDateTime at) {
        this.status = RecipientStatus.SENDING;
        this.claimedAt = at;
    }

    /** @param failureReason 성공이면 null */
    public void finish(String failureReason, OffsetDateTime at) {
        this.status = failureReason == null ? RecipientStatus.SENT : RecipientStatus.FAILED;
        this.failureReason = failureReason;
        this.sentAt = at;
    }

    /** 실패한 사람을 다시 대기로 돌린다. */
    public void retry() {
        this.status = RecipientStatus.READY;
        this.failureReason = null;
        this.claimedAt = null;
        this.sentAt = null;
    }
}
