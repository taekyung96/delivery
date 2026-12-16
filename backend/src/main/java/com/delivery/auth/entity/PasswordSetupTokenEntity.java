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
 * 비밀번호 설정 링크 토큰. 1회용·1시간 유효 (S6, 2026-12-16 추가 결정).
 */
@Entity
@Table(name = "tb_password_setup_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PasswordSetupTokenEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "password_setup_token_id")
    private Long passwordSetupTokenId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "used_yn", nullable = false)
    private boolean used;

    private PasswordSetupTokenEntity(Long userId, String tokenHash, OffsetDateTime expiresAt) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    /** 새 비밀번호 설정 토큰을 발급 상태로 만든다. */
    public static PasswordSetupTokenEntity issue(Long userId, String tokenHash, OffsetDateTime expiresAt) {
        return new PasswordSetupTokenEntity(userId, tokenHash, expiresAt);
    }

    public boolean isExpired(OffsetDateTime now) {
        return !expiresAt.isAfter(now);
    }

    /** 사용 처리한다 (1회용). */
    public void markUsed() {
        this.used = true;
    }
}
