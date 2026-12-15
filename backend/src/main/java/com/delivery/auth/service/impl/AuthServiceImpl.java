package com.delivery.auth.service.impl;

import com.delivery.auth.entity.RefreshTokenEntity;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.repository.RefreshTokenRepository;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.MemberSummaryVo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * 이메일 로그인·재발급·로그아웃 구현 (ADR 0006, 0016).
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final MemberService memberService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    /** 없는 이메일로 로그인할 때 비교에 쓰는 해시. 실제 계정 비교와 걸리는 시간을 맞추기 위한 값이다. */
    private final String dummyPasswordHash;

    public AuthServiceImpl(MemberService memberService, RefreshTokenRepository refreshTokenRepository,
                           JwtProvider jwtProvider, JwtProperties jwtProperties,
                           PasswordEncoder passwordEncoder, Clock clock) {
        this.memberService = memberService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtProvider = jwtProvider;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Override
    @Transactional
    public AuthTokens login(AuthLoginRequestVo request) {
        Optional<MemberCredentialVo> credential = memberService.findCredentialByEmail(request.email());
        // 없는 이메일도 BCrypt 비교를 한 번 해서, 응답 시간 차이로 가입 여부를 알 수 없게 한다
        String encodedPassword = credential.map(MemberCredentialVo::encodedPassword).orElse(dummyPasswordHash);
        boolean matches = passwordEncoder.matches(request.password(), encodedPassword);
        if (credential.isEmpty() || !matches) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return issueTokens(credential.get().memberId());
    }

    // 재사용 감지 시 전체 폐기는 예외를 던져도 커밋돼야 한다
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthTokens refresh(String refreshToken) {
        RefreshTokenEntity saved = findByRawToken(refreshToken);
        OffsetDateTime now = OffsetDateTime.now(clock);

        // 이미 폐기된(교체된) 토큰이 다시 오면 탈취로 보고 그 회원의 토큰을 모두 폐기한다 (ADR 0006)
        if (refreshTokenRepository.revokeIfActive(saved.getId(), now) == 0) {
            refreshTokenRepository.revokeAllByMemberId(saved.getMemberId(), now);
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        if (saved.isExpired(now)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return issueTokens(saved.getMemberId());
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(refreshToken))
                .ifPresent(token -> refreshTokenRepository.revokeIfActive(token.getId(), OffsetDateTime.now(clock)));
    }

    private RefreshTokenEntity findByRawToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return refreshTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(refreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
    }

    private AuthTokens issueTokens(Long memberId) {
        MemberSummaryVo member = memberService.getSummary(memberId);
        String refreshToken = generateRefreshToken();
        OffsetDateTime expiresAt = OffsetDateTime.now(clock).plus(jwtProperties.refreshTokenTtl());
        refreshTokenRepository.save(RefreshTokenEntity.issue(memberId, CryptoUtils.sha256Hex(refreshToken), expiresAt));
        return new AuthTokens(jwtProvider.createAccessToken(memberId, member.role()), refreshToken, member);
    }

    /** 32바이트 무작위 값(base64url). JWT가 아니라 DB 조회용 불투명 토큰이다. */
    private String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
