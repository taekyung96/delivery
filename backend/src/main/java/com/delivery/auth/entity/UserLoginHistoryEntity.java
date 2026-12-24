package com.delivery.auth.entity;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.time.OffsetDateTime;

/**
 * 로그인 시도 이력. 성공·실패를 모두 남기는 추가 전용(append-only) 로그라 행을 고치지 않는다 (S1·S5).
 * updated_at이 없어 BaseTimeEntity를 쓰지 않고, 생성 시각도 호출하는 쪽이 넘긴 Clock 기준 시각을 그대로 쓴다.
 */
@Entity
@Table(name = "tb_user_login_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserLoginHistoryEntity {

    /** 이메일·비밀번호 불일치. */
    public static final String FAILURE_REASON_BAD_CREDENTIALS = "BAD_CREDENTIALS";
    /** 2차 인증 코드·복구 코드 불일치. 비밀번호 불일치와 합쳐서 잠금을 센다 (T6). */
    public static final String FAILURE_REASON_OTP_MISMATCH = "OTP_MISMATCH";
    /** 잠금 중 시도(이미 잠긴 상태에서 또 틀렸거나, 맞는 비밀번호였지만 거부됨). */
    public static final String FAILURE_REASON_LOCKED = "LOCKED";
    /** 연속 실패가 5번째에 도달해 이번 실패로 잠금이 시작됨 — 잠금 계산의 기준점이 되는 행. */
    public static final String FAILURE_REASON_LOCK_STARTED = "LOCK_STARTED";
    /** 인증은 맞았지만 정지된 계정이라 거부됨. 잠금 계산에는 세지 않는다. */
    public static final String FAILURE_REASON_SUSPENDED = "SUSPENDED";
    /** 비밀번호는 맞지만 허용하지 않은 IP에서 온 운영자 로그인. 잠금에는 세지 않는다 (ADR 0045). */
    public static final String FAILURE_REASON_IP_BLOCKED = "IP_BLOCKED";
    /** 간편 로그인 처리 중 오류. */
    public static final String FAILURE_REASON_SOCIAL_ERROR = "SOCIAL_ERROR";
    /**
     * 로그인된 상태에서 비밀번호 변경 API(POST /api/auth/password)로 현재 비밀번호를 대입하다 틀림.
     * 탈취한 세션 쿠키로 로그인 잠금(D1)을 우회해 현재 비밀번호를 알아내려는 시도를 막기 위해 별도로 센다.
     */
    public static final String FAILURE_REASON_PASSWORD_CHANGE_MISMATCH = "PASSWORD_CHANGE_MISMATCH";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "login_history_id")
    private Long loginHistoryId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_email_hash", length = 64)
    private String userEmailHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "login_type", nullable = false, length = 20)
    private LoginType loginType;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "success_yn", nullable = false)
    private boolean success;

    @Column(name = "failure_reason", length = 30)
    private String failureReason;

    @Column(name = "client_ip", nullable = false, length = 45)
    private String clientIp;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private UserLoginHistoryEntity(Long userId, String userEmailHash, LoginType loginType, boolean success,
                                    String failureReason, String clientIp, String userAgent,
                                    OffsetDateTime createdAt) {
        this.userId = userId;
        this.userEmailHash = userEmailHash;
        this.loginType = loginType;
        this.success = success;
        this.failureReason = failureReason;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.createdAt = createdAt;
    }

    /** 로그인 성공 이력을 만든다. */
    public static UserLoginHistoryEntity success(Long userId, String userEmailHash, LoginType loginType,
                                                   String clientIp, String userAgent, OffsetDateTime createdAt) {
        return new UserLoginHistoryEntity(userId, userEmailHash, loginType, true, null, clientIp, userAgent,
                createdAt);
    }

    /**
     * 로그인 실패 이력을 만든다.
     *
     * @param failureReason FAILURE_REASON_BAD_CREDENTIALS | FAILURE_REASON_LOCKED | FAILURE_REASON_LOCK_STARTED
     *                       | FAILURE_REASON_SOCIAL_ERROR | FAILURE_REASON_SUSPENDED | FAILURE_REASON_OTP_MISMATCH
     */
    public static UserLoginHistoryEntity failure(Long userId, String userEmailHash, LoginType loginType,
                                                   String failureReason, String clientIp, String userAgent,
                                                   OffsetDateTime createdAt) {
        return new UserLoginHistoryEntity(userId, userEmailHash, loginType, false, failureReason, clientIp,
                userAgent, createdAt);
    }
}
