package com.delivery.member.entity;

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

/**
 * 회원. 손님은 간편 로그인, 사장님·운영자는 이메일 + 비밀번호로 로그인한다.
 */
@Entity
@Table(name = "member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "email_enc")
    private String email;

    @Column(name = "email_hash", length = 64)
    private String emailHash;

    @Column(name = "password", length = 100)
    private String password;

    @Column(name = "nickname", nullable = false, length = 50)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private MemberRole role;

    private MemberEntity(String email, String emailHash, String password, String nickname, MemberRole role) {
        this.email = email;
        this.emailHash = emailHash;
        this.password = password;
        this.nickname = nickname;
        this.role = role;
    }

    /**
     * 이메일 로그인 회원(사장님·운영자)을 만든다.
     *
     * @param emailHash       정규화한 이메일의 HMAC
     * @param encodedPassword BCrypt 해시
     */
    public static MemberEntity createEmailMember(String email, String emailHash, String encodedPassword,
                                                 String nickname, MemberRole role) {
        if (role == MemberRole.CUSTOMER) {
            throw new IllegalArgumentException("손님은 간편 로그인으로만 가입해요");
        }
        return new MemberEntity(email, emailHash, encodedPassword, nickname, role);
    }

    /**
     * 간편 로그인 손님 회원을 만든다. 이메일·비밀번호는 저장하지 않는다.
     */
    public static MemberEntity createSocialMember(String nickname) {
        return new MemberEntity(null, null, null, nickname, MemberRole.CUSTOMER);
    }
}
