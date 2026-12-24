package com.delivery.notice.entity;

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
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.type.YesNoConverter;

import java.time.OffsetDateTime;

/**
 * 공지·이벤트. 삭제는 숨김 처리(use_yn='N')다.
 */
@Entity
// 바뀐 컬럼만 UPDATE — 내용 저장과 사진 연결이 서로의 값을 옛값으로 덮지 않게 한다
@DynamicUpdate
@Table(name = "tb_notice")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoticeEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notice_id")
    private Long noticeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notice_type", nullable = false, length = 20)
    private NoticeType noticeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "notice_audience", nullable = false, length = 20)
    private NoticeAudience noticeAudience;

    @Column(name = "notice_title", nullable = false, length = 100)
    private String noticeTitle;

    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "popup_yn", nullable = false)
    private boolean popup;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "important_yn", nullable = false)
    private boolean important;

    // 사진은 즉시 올리므로 버전을 올리지 않는다 — 편집 중인 화면의 저장이 충돌하지 않게 한다
    @OptimisticLock(excluded = true)
    @Column(name = "image_attach_file_group_id")
    private Long imageAttachFileGroupId;

    // 첨부는 파일 API로 따로 바꾸므로 버전을 올리지 않는다
    @OptimisticLock(excluded = true)
    @Column(name = "attach_file_group_id")
    private Long attachFileGroupId;

    @Column(name = "created_by_user_id", nullable = false, updatable = false)
    private Long createdByUserId;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use = true;

    /** 새 공지. 내용은 {@link #edit}로 채운다. */
    public static NoticeEntity writtenBy(Long createdByUserId) {
        NoticeEntity notice = new NoticeEntity();
        notice.createdByUserId = createdByUserId;
        return notice;
    }

    /** 내용을 바꾼다. 본문은 정화가 끝난 값만 받는다. */
    public void edit(NoticeType noticeType, NoticeAudience noticeAudience, String noticeTitle, String bodyHtml,
            OffsetDateTime startsAt, OffsetDateTime endsAt, boolean popup, boolean important) {
        this.noticeType = noticeType;
        this.noticeAudience = noticeAudience;
        this.noticeTitle = noticeTitle;
        this.bodyHtml = bodyHtml;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.popup = popup;
        this.important = important;
    }

    public void linkImageGroup(Long imageAttachFileGroupId) {
        this.imageAttachFileGroupId = imageAttachFileGroupId;
    }

    /** 사진 연결만 끊는다. */
    public void unlinkImage() {
        this.imageAttachFileGroupId = null;
    }

    public void linkAttachGroup(Long attachFileGroupId) {
        this.attachFileGroupId = attachFileGroupId;
    }

    public void delete() {
        this.use = false;
    }

    public NoticeStatus statusAt(OffsetDateTime now) {
        return NoticeStatus.of(startsAt, endsAt, now);
    }
}
