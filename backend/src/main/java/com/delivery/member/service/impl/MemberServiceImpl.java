package com.delivery.member.service.impl;

import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.EmailUtils;
import com.delivery.member.entity.MemberEntity;
import com.delivery.member.entity.MemberRole;
import com.delivery.member.repository.MemberRepository;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.MemberSummaryVo;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * 회원 등록·조회 구현.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private static final String ADMIN_NICKNAME = "운영자";
    /** BCrypt가 처리하는 비밀번호 최대 길이(바이트). 한글은 1자가 3바이트라 글자 수 검사만으로는 막지 못한다. */
    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final CryptoProperties cryptoProperties;

    @Override
    @Transactional
    public OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request) {
        requireBcryptLength(request.password());
        String emailHash = hashEmail(request.email());
        if (memberRepository.existsByEmailHash(emailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        MemberEntity owner = MemberEntity.createEmailMember(request.email().trim(), emailHash,
                passwordEncoder.encode(request.password()), request.nickname(), MemberRole.OWNER);
        try {
            MemberEntity saved = memberRepository.save(owner);
            return new OwnerRegisterResponseVo(saved.getId(), saved.getNickname());
        } catch (DataIntegrityViolationException e) {
            // existsByEmailHash 확인과 저장 사이에 동시 등록이 끼어든 경우 — 유니크 제약 위반을 중복 이메일로 변환
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    @Override
    @Transactional
    public void createAdminIfAbsent(String email, String rawPassword) {
        requireBcryptLength(rawPassword);
        String emailHash = hashEmail(email);
        Optional<MemberEntity> existing = memberRepository.findByEmailHash(emailHash);
        if (existing.isPresent()) {
            if (existing.get().getRole() != MemberRole.ADMIN) {
                log.warn("ADMIN_EMAIL이 운영자가 아닌 회원으로 이미 등록돼 있어요");
            }
            return;
        }
        memberRepository.save(MemberEntity.createEmailMember(email.trim(), emailHash,
                passwordEncoder.encode(rawPassword), ADMIN_NICKNAME, MemberRole.ADMIN));
        log.info("운영자 계정을 만들었어요");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberCredentialVo> findCredentialByEmail(String email) {
        return memberRepository.findByEmailHash(hashEmail(email))
                .filter(member -> member.getPassword() != null)
                .map(member -> new MemberCredentialVo(member.getId(), member.getPassword(), member.getRole()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberSummaryVo> findSummary(Long memberId) {
        return memberRepository.findById(memberId)
                .map(member -> new MemberSummaryVo(member.getId(), member.getNickname(), member.getRole()));
    }

    private void requireBcryptLength(String rawPassword) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "비밀번호가 너무 길어요 (한글은 24자까지)");
        }
    }

    private String hashEmail(String email) {
        return CryptoUtils.hmac(EmailUtils.normalize(email), cryptoProperties.hmacKeyBytes());
    }
}
