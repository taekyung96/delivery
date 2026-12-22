package com.delivery.mail.entity;

import com.delivery.global.crypto.EncryptConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.time.OffsetDateTime;

/**
 * 메일 발송 이력. 추가 전용(append-only) 로그라 행을 고치지 않는다 — updated_at이 없어 BaseTimeEntity를
 * 쓰지 않고, tb_user_login_history와 같은 이유로 생성 시각도 호출하는 쪽이 넘긴 시각을 그대로 쓴다.
 * 링크·토큰 원문은 담지 않는다.
 */
@Entity
@Table(name = "tb_mail_send_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MailSendHistoryEntity {

    /** 메일 설정(spring.mail.password)이 비어 있어 발송 자체를 건너뛴 경우 (D5). */
    public static final String FAILURE_REASON_MAIL_DISABLED = "MAIL_DISABLED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mail_send_history_id")
    private Long mailSendHistoryId;

    @Column(name = "template_code", length = 50)
    private String templateCode;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "mail_campaign_id")
    private Long mailCampaignId;

    @Column(name = "campaign_name", length = 100)
    private String campaignName;

    @Column(name = "recipient_name", length = 50)
    private String recipientName;

    @Column(name = "recipient_email_hash", length = 64)
    private String recipientEmailHash;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "recipient_email_enc", nullable = false)
    private String recipientEmail;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "success_yn", nullable = false)
    private boolean success;

    /** 운영자가 자기 주소로 보낸 테스트 발송인지. */
    @Convert(converter = YesNoConverter.class)
    @Column(name = "test_yn", nullable = false)
    private boolean test;

    @Column(name = "failure_reason", length = 100)
    private String failureReason;

    @Column(name = "sent_at", nullable = false)
    private OffsetDateTime sentAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private MailSendHistoryEntity(String templateCode, Long userId, String recipientEmail, String failureReason,
                                   OffsetDateTime at, boolean test) {
        this.templateCode = templateCode;
        this.userId = userId;
        this.recipientEmail = recipientEmail;
        this.success = failureReason == null;
        this.failureReason = failureReason;
        this.sentAt = at;
        this.createdAt = at;
        this.test = test;
    }

    /**
     * 발송 시도 1건을 만든다.
     *
     * @param failureReason 성공이면 null, 실패면 짧은 예외 클래스명 또는 {@link #FAILURE_REASON_MAIL_DISABLED}
     */
    public static MailSendHistoryEntity of(String templateCode, Long userId, String recipientEmail,
                                             String failureReason, OffsetDateTime at, boolean test) {
        return new MailSendHistoryEntity(templateCode, userId, recipientEmail, failureReason, at, test);
    }

    /** 캠페인 발송 정보를 덧붙인다. */
    public MailSendHistoryEntity forCampaign(Long mailCampaignId, String campaignName, String recipientName,
                                              String recipientEmailHash) {
        this.mailCampaignId = mailCampaignId;
        this.campaignName = campaignName;
        this.recipientName = recipientName;
        this.recipientEmailHash = recipientEmailHash;
        return this;
    }
}
