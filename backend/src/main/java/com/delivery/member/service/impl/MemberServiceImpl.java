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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 회원 등록·조회 구현.
 */
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private static final String ADMIN_NICKNAME = "운영자";

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final CryptoProperties cryptoProperties;

    @Override
    @Transactional
    public OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request) {
        String emailHash = hashEmail(request.email());
        if (memberRepository.existsByEmailHash(emailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        MemberEntity owner = MemberEntity.createEmailMember(request.email().trim(), emailHash,
                passwordEncoder.encode(request.password()), request.nickname(), MemberRole.OWNER);
        MemberEntity saved = memberRepository.save(owner);
        return new OwnerRegisterResponseVo(saved.getId(), saved.getNickname());
    }

    @Override
    @Transactional
    public void createAdminIfAbsent(String email, String rawPassword) {
        String emailHash = hashEmail(email);
        if (memberRepository.existsByEmailHash(emailHash)) {
            return;
        }
        memberRepository.save(MemberEntity.createEmailMember(email.trim(), emailHash,
                passwordEncoder.encode(rawPassword), ADMIN_NICKNAME, MemberRole.ADMIN));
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
    public MemberSummaryVo getSummary(Long memberId) {
        MemberEntity member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        return new MemberSummaryVo(member.getId(), member.getNickname(), member.getRole());
    }

    private String hashEmail(String email) {
        return CryptoUtils.hmac(EmailUtils.normalize(email), cryptoProperties.hmacKeyBytes());
    }
}
