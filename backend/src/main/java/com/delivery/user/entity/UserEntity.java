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
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.type.YesNoConverter;

import java.time.OffsetDateTime;

/**
 * 회원. 손님은 간편 로그인, 사장님·운영자는 이메일 + 비밀번호로 로그인한다.
 */
// 바뀐 컬럼만 저장한다 — 동시에 처리된 탈퇴를 다른 변경이 되돌리지 않게 한다
@DynamicUpdate
@Entity
@Table(name = "tb_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity extends BaseTimeEntity {

    private static final String WITHDRAWN_NAME = "탈퇴한 회원";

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

    @Enumerated(EnumType.STRING)
    @Column(name = "user_status", nullable = false, length = 20)
    private UserStatus userStatus = UserStatus.ACTIVE;

    /** Access 토큰 즉시 무효화 기준 시각 (A2). */
    @Column(name = "credentials_changed_at")
    private OffsetDateTime credentialsChangedAt;

    @Column(name = "withdrawn_at")
    private OffsetDateTime withdrawnAt;

    /** 운영자만 값이 있다. */
    @Column(name = "admin_role_id")
    private Long adminRoleId;

    private UserEntity(String userEmail, String userEmailHash, String userPassword, String userName, UserRole userRole) {
        this.userEmail = userEmail;
        this.userEmailHash = userEmailHash;
        this.userPassword = userPassword;
        this.userName = userName;
        this.userRole = userRole;
    }

    /**
     * 이메일 로그인 회원(사장님)을 만든다.
     *
     * @param userEmailHash   정규화한 이메일의 HMAC
     * @param encodedPassword BCrypt 해시
     */
    public static UserEntity createEmailUser(String userEmail, String userEmailHash, String encodedPassword,
                                              String userName, UserRole userRole) {
        if (userRole == UserRole.CUSTOMER) {
            throw new IllegalArgumentException("손님은 간편 로그인으로만 가입해요");
        }
        if (userRole == UserRole.ADMIN) {
            throw new IllegalArgumentException("운영자는 createAdmin으로 만들어요");
        }
        return new UserEntity(userEmail, userEmailHash, encodedPassword, userName, userRole);
    }

    /** 운영자를 만든다. 비밀번호 설정 링크로 초대할 때는 encodedPassword가 null이다. */
    public static UserEntity createAdmin(String userEmail, String userEmailHash, String encodedPassword,
                                         String userName, Long adminRoleId) {
        UserEntity admin = new UserEntity(userEmail, userEmailHash, encodedPassword, userName, UserRole.ADMIN);
        admin.adminRoleId = adminRoleId;
        return admin;
    }

    public void changeAdminRole(Long adminRoleId) {
        this.adminRoleId = adminRoleId;
    }

    /**
     * 간편 로그인 손님 회원을 만든다. 이메일·비밀번호는 저장하지 않는다.
     */
    public static UserEntity createSocialUser(String userName) {
        return new UserEntity(null, null, null, userName, UserRole.CUSTOMER);
    }

    public void changeName(String userName) {
        this.userName = userName;
    }

    /** 로그인 성공 시각을 기록한다 (S5). */
    public void recordLogin(OffsetDateTime at) {
        this.lastLoginAt = at;
    }

    /** 비밀번호를 바꾼다. 다음 로그인 필수 변경 표시를 해제하고 토큰 무효화 기준 시각을 갱신한다 (A2). */
    public void changePassword(String encodedPassword, OffsetDateTime at) {
        this.userPassword = encodedPassword;
        this.passwordChangedAt = at;
        this.credentialsChangedAt = at;
        this.passwordChangeRequired = false;
    }

    /** 다음 로그인 때 비밀번호 변경을 강제한다 (S3, 운영자 초기 비밀번호). */
    public void requirePasswordChange() {
        this.passwordChangeRequired = true;
    }

    /** 계정을 정지한다. 토큰 무효화 기준 시각도 갱신해 이미 발급된 토큰을 즉시 무효화한다 (A1·A2). */
    public void suspend(OffsetDateTime at) {
        this.userStatus = UserStatus.SUSPENDED;
        this.credentialsChangedAt = at;
    }

    /** 정지를 해제한다. */
    public void activate() {
        this.userStatus = UserStatus.ACTIVE;
    }

    /** 탈퇴한다. 이름을 지우고 이미 발급된 토큰을 막는다. */
    public void withdraw(OffsetDateTime at) {
        this.userName = WITHDRAWN_NAME;
        this.userStatus = UserStatus.WITHDRAWN;
        this.credentialsChangedAt = at;
        this.withdrawnAt = at;
    }

    public boolean isActive() {
        return this.userStatus == UserStatus.ACTIVE;
    }

    /**
     * 비밀번호는 그대로 두고 Access 토큰 무효화 기준 시각만 갱신한다. 로그인된 상태에서 비밀번호 변경 API로
     * 현재 비밀번호를 대입하는 시도가 임계치를 넘었을 때, 비밀번호를 바꾸지 않고도 지금 들고 있는 토큰을
     * 죽이기 위해 쓴다.
     */
    public void invalidateCredentials(OffsetDateTime at) {
        this.credentialsChangedAt = at;
    }
}
