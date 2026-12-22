package com.delivery.notice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 공지 읽음. 저장은 {@code NoticeRepository}의 ON CONFLICT 쿼리로만 한다. */
@Entity
@Table(name = "tb_notice_read")
@IdClass(NoticeReadId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoticeReadEntity {

    @Id
    @Column(name = "notice_id")
    private Long noticeId;

    @Id
    @Column(name = "user_id")
    private Long userId;
}
