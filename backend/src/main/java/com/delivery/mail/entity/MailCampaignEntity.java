package com.delivery.mail.entity;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.user.entity.OwnerFilter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 메일 캠페인. 템플릿 내용을 복사해 두고, DRAFT → SENDING → DONE으로 바뀐다(실패 다시 보내기는 DONE → SENDING).
 */
@Entity
@Table(name = "tb_mail_campaign")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MailCampaignEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mail_campaign_id")
    private Long mailCampaignId;

    @Column(name = "campaign_name", nullable = false, length = 100)
    private String campaignName;

    @Column(name = "template_code", nullable = false, length = 50)
    private String templateCode;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "body_text", nullable = false)
    private String bodyText;

    @Column(name = "variables_json", nullable = false)
    private String variablesJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "recipient_source", length = 20)
    private RecipientSource recipientSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_filter", length = 20)
    private OwnerFilter ownerFilter;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "common_values_enc")
    private String commonValuesJson;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "upload_file_name_enc")
    private String uploadFileName;

    @Enumerated(EnumType.STRING)
    @Column(name = "campaign_status", nullable = false, length = 20)
    private CampaignStatus status;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public MailCampaignEntity(String campaignName, Long createdByUserId) {
        this.campaignName = campaignName;
        this.createdByUserId = createdByUserId;
        this.status = CampaignStatus.DRAFT;
    }

    /** 템플릿 내용을 복사한다. 다른 템플릿의 명단·공통 값은 버린다. */
    public void useTemplate(String templateCode, String subject, String bodyHtml, String bodyText,
                             String variablesJson) {
        requireDraft();
        this.templateCode = templateCode;
        this.variablesJson = variablesJson;
        this.commonValuesJson = null;
        this.uploadFileName = null;
        editContent(subject, bodyHtml, bodyText);
    }

    public void editContent(String subject, String bodyHtml, String bodyText) {
        requireDraft();
        this.subject = subject;
        this.bodyHtml = bodyHtml;
        this.bodyText = bodyText;
    }

    public void rename(String campaignName) {
        requireDraft();
        this.campaignName = campaignName;
    }

    public void chooseRecipients(RecipientSource source, OwnerFilter ownerFilter, String commonValuesJson) {
        requireDraft();
        this.recipientSource = source;
        this.ownerFilter = ownerFilter;
        this.commonValuesJson = commonValuesJson;
    }

    public void uploaded(String fileName) {
        requireDraft();
        this.recipientSource = RecipientSource.UPLOAD;
        this.uploadFileName = fileName;
    }

    public void startSending(OffsetDateTime at) {
        requireDraft();
        this.status = CampaignStatus.SENDING;
        this.startedAt = at;
    }

    public void complete(OffsetDateTime at) {
        require(CampaignStatus.SENDING);
        this.status = CampaignStatus.DONE;
        this.completedAt = at;
    }

    /** 실패한 사람에게 다시 보낸다. */
    public void reopen() {
        require(CampaignStatus.DONE);
        this.status = CampaignStatus.SENDING;
        this.completedAt = null;
    }

    public void requireDraft() {
        require(CampaignStatus.DRAFT);
    }

    /** 보내는 중에는 지울 수 없다. */
    public void requireDeletable() {
        if (status == CampaignStatus.SENDING) {
            throw new BusinessException(ErrorCode.MAIL_CAMPAIGN_STATE);
        }
    }

    private void require(CampaignStatus expected) {
        if (status != expected) {
            throw new BusinessException(ErrorCode.MAIL_CAMPAIGN_STATE);
        }
    }
}
