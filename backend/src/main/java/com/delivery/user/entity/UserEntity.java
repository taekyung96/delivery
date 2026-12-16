package com.delivery.user.entity;

import com.delivery.global.crypto.EncryptConverter;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.time.OffsetDateTime;

/**
 * 회원. 손님은 간편 로그인, 사장님·운영자는 이메일 + 비밀번호로 로그인한다.
 */
@Entity
@Table(name = "tb_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "user_email_enc")
    private String userEmail;

    @Column(name = "user_email_hash", length = 64)
    private String userEmailHash;

    @Column(name = "user_password", length = 100)
    private String userPassword;

    @Column(name = "user_name", nullable = false, length = 50)
    private String userName;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_role", nullable = false, length = 20)
    private UserRole userRole;

    @Column(name = "last_login_at")
    private OffsetDateTime lastLoginAt;

    @Column(name = "password_changed_at")
    private OffsetDateTime passwordChangedAt;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "password_change_required_yn", nullable = false)
    private boolean passwordChangeRequired;

    private UserEntity(String userEmail, String userEmailHash, String userPassword, String userName, UserRole userRole) {
        this.userEmail = userEmail;
        this.userEmailHash = userEmailHash;
        this.userPassword = userPassword;
        this.userName = userName;
        this.userRole = userRole;
    }

    /**
     * 이메일 로그인 회원(사장님·운영자)을 만든다.
     *
     * @param userEmailHash   정규화한 이메일의 HMAC
     * @param encodedPassword BCrypt 해시
     */
    public static UserEntity createEmailUser(String userEmail, String userEmailHash, String encodedPassword,
                                              String userName, UserRole userRole) {
        if (userRole == UserRole.CUSTOMER) {
            throw new IllegalArgumentException("손님은 간편 로그인으로만 가입해요");
        }
        return new UserEntity(userEmail, userEmailHash, encodedPassword, userName, userRole);
    }

    /**
     * 간편 로그인 손님 회원을 만든다. 이메일·비밀번호는 저장하지 않는다.
     */
    public static UserEntity createSocialUser(String userName) {
        return new UserEntity(null, null, null, userName, UserRole.CUSTOMER);
    }

    /** 로그인 성공 시각을 기록한다 (S5). */
    public void recordLogin(OffsetDateTime at) {
        this.lastLoginAt = at;
    }
}
