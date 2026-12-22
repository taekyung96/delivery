package com.delivery.auth.entity;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

/** 회원의 인증 앱 연결. 행은 {@code UserOtpRepository.insertIfAbsent}가 만든다. */
@Entity
@Table(name = "tb_user_otp")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserOtpEntity extends BaseTimeEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "otp_secret_enc")
    private String otpSecret;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "pending_secret_enc")
    private String pendingSecret;

    @Column(name = "last_used_step")
    private Long lastUsedStep;

    @Column(name = "registered_at")
    private OffsetDateTime registeredAt;

    public boolean isRegistered() {
        return otpSecret != null;
    }

    /** 새 비밀키를 대기시킨다. 코드 확인 전까지 기존 연결은 그대로다 (T8). */
    public void startSetup(String secret) {
        this.pendingSecret = secret;
    }

    /** 대기 중인 비밀키로 연결을 바꾼다. */
    public void completeSetup(long usedStep, OffsetDateTime now) {
        this.otpSecret = pendingSecret;
        this.pendingSecret = null;
        this.lastUsedStep = usedStep;
        this.registeredAt = now;
    }

    public void useStep(long step) {
        this.lastUsedStep = step;
    }

    /** 2차 인증 대기 토큰에 담는 값. 비밀번호가 바뀌거나 인증 앱을 다시 연결하면 달라진다. */
    public String pendingStamp(OffsetDateTime credentialsChangedAt) {
        return micros(credentialsChangedAt) + ":" + micros(registeredAt);
    }

    // DB가 마이크로초까지만 저장해 같은 단위로 맞춘다
    private static long micros(OffsetDateTime at) {
        return at == null ? 0 : ChronoUnit.MICROS.between(java.time.Instant.EPOCH, at.toInstant());
    }
}
