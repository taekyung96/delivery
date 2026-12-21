package com.delivery.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 비밀번호 변경 이력. 추가 전용(append-only) 로그라 행을 고치지 않는다 (A3, 최근 비밀번호 재사용 금지).
 * updated_at이 없어 BaseTimeEntity를 쓰지 않는다 (tb_user_login_history와 같은 이유).
 */
@Entity
@Table(name = "tb_user_password_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserPasswordHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "password_history_id")
    private Long passwordHistoryId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "user_password", nullable = false, length = 100)
    private String userPassword;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private UserPasswordHistoryEntity(Long userId, String userPassword, OffsetDateTime createdAt) {
        this.userId = userId;
        this.userPassword = userPassword;
        this.createdAt = createdAt;
    }

    /** 새로 설정한(또는 지금 쓰는) 비밀번호를 이력 1건으로 남긴다. */
    public static UserPasswordHistoryEntity create(Long userId, String userPassword, OffsetDateTime createdAt) {
        return new UserPasswordHistoryEntity(userId, userPassword, createdAt);
    }
}
