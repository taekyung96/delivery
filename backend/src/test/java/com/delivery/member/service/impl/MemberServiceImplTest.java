package com.delivery.member.service.impl;

import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.member.entity.MemberEntity;
import com.delivery.member.repository.MemberRepository;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 동시 등록 경쟁으로 DB 유니크 제약을 위반했을 때 DUPLICATE_EMAIL로 바뀌는지,
 * BCrypt 한도(72바이트)를 넘는 비밀번호가 500 대신 INVALID_INPUT이 되는지 확인한다.
 */
class MemberServiceImplTest {

    private static String randomBase64Key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final MemberRepository memberRepository = mock(MemberRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final CryptoProperties cryptoProperties = new CryptoProperties(randomBase64Key(), randomBase64Key());
    private final MemberServiceImpl memberService =
            new MemberServiceImpl(memberRepository, passwordEncoder, cryptoProperties);

    @Test
    void registerOwner_concurrentUniqueViolation_translatedToDuplicateEmail() {
        when(memberRepository.existsByEmailHash(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(memberRepository.save(any(MemberEntity.class)))
                .thenThrow(new DataIntegrityViolationException("member_email_hash_uk"));

        assertThatThrownBy(() -> memberService.registerOwner(
                new OwnerRegisterRequestVo("owner@test.com", "password123", "사장님")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    void registerOwner_passwordOver72Bytes_rejectedAsInvalidInput() {
        // 한글 25자 = 75바이트. 글자 수 검사(8~64자)는 통과하지만 BCrypt 한도를 넘는다
        String koreanPassword = "가".repeat(25);

        assertThatThrownBy(() -> memberService.registerOwner(
                new OwnerRegisterRequestVo("owner@test.com", koreanPassword, "사장님")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verify(passwordEncoder, never()).encode(any());
    }
}
