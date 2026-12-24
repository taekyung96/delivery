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

/** 복구 코드 1개. 원문은 저장하지 않고 해시만 둔다. */
@Entity
@Table(name = "tb_user_otp_recovery_code")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserOtpRecoveryCodeEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_otp_recovery_code_id")
    private Long userOtpRecoveryCodeId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "recovery_code_hash", nullable = false, length = 64)
    private String recoveryCodeHash;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "used_yn", nullable = false)
    private boolean used;

    public static UserOtpRecoveryCodeEntity issue(Long userId, String recoveryCodeHash) {
        UserOtpRecoveryCodeEntity code = new UserOtpRecoveryCodeEntity();
        code.userId = userId;
        code.recoveryCodeHash = recoveryCodeHash;
        return code;
    }

    public void use() {
        this.used = true;
    }
}
