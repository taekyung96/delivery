package com.delivery.auth.entity;

import com.delivery.global.entity.BaseTimeEntity;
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
 * Refresh 토큰. 원문이 아니라 SHA-256 해시만 저장한다 (ADR 0006).
 */
@Entity
@Table(name = "tb_refresh_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshTokenEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "refresh_token_id")
    private Long refreshTokenId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "revoked_yn", nullable = false)
    private boolean revoked;

    /** 마지막으로 화면을 사용한 일시. 재발급해도 그대로 옮긴다. */
    @Column(name = "last_active_at", nullable = false)
    private OffsetDateTime lastActiveAt;

    /** 로그인할 때 비밀번호가 만료돼 있었는지. 재발급해도 그대로 옮긴다. */
    @Convert(converter = YesNoConverter.class)
    @Column(name = "password_expired_yn", nullable = false)
    private boolean passwordExpired;

    private RefreshTokenEntity(Long userId, String tokenHash, OffsetDateTime expiresAt,
                               OffsetDateTime lastActiveAt, boolean passwordExpired) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.lastActiveAt = lastActiveAt;
        this.passwordExpired = passwordExpired;
    }

    /** 새 Refresh 토큰을 발급 상태로 만든다. */
    public static RefreshTokenEntity issue(Long userId, String tokenHash, OffsetDateTime expiresAt,
                                           OffsetDateTime lastActiveAt, boolean passwordExpired) {
        return new RefreshTokenEntity(userId, tokenHash, expiresAt, lastActiveAt, passwordExpired);
    }

    public boolean isExpired(OffsetDateTime now) {
        return !expiresAt.isAfter(now);
    }
}
