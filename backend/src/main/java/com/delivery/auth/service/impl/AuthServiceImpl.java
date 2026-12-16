package com.delivery.auth.service.impl;

import com.delivery.auth.entity.RefreshTokenEntity;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.oauth.OAuthUserInfo;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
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
    /**
     * 같은 Refresh 토큰이 이미 교체된 직후(유예 시간 안)에 다시 오면 다른 탭의 정상 재발급으로 보고
     * 전체 폐기 없이 거부만 한다. 모든 탭이 같은 쿠키를 공유해 Access 토큰이 동시에 만료되면
     * 여러 탭이 같은 Refresh 토큰으로 동시에 재발급을 시도할 수 있기 때문이다.
     */
    private static final Duration REUSE_GRACE = Duration.ofSeconds(10);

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

    // 비밀번호 비교(BCrypt) 중에는 DB 커넥션을 쥐고 있지 않도록 트랜잭션을 걸지 않는다.
    // findCredentialByEmail·issueTokens 안의 조회·저장은 각자 자기 트랜잭션에서 실행된다.
    @Override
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

    // findMemberIdBySocial·registerSocialCustomer·issueTokens 안의 조회·저장은 각자 자기 트랜잭션에서
    // 실행된다. 로그인과 같은 이유로 이 메서드 자체는 트랜잭션을 걸지 않는다.
    @Override
    public AuthTokens loginSocial(OAuthUserInfo info) {
        Long memberId = memberService.findMemberIdBySocial(info.provider(), info.providerUserId())
                .orElseGet(() -> registerSocialMember(info));
        return issueTokens(memberId);
    }

    /** 같은 제공자 계정으로 동시에 첫 로그인하면 social_account 유니크 제약을 위반할 수 있어 다시 조회한다. */
    private Long registerSocialMember(OAuthUserInfo info) {
        try {
            return memberService.registerSocialCustomer(info.provider(), info.providerUserId(), info.nickname());
        } catch (DataIntegrityViolationException e) {
            return memberService.findMemberIdBySocial(info.provider(), info.providerUserId())
                    .orElseThrow(() -> e);
        }
    }

    // 재사용 감지 시 전체 폐기는 예외를 던져도 커밋돼야 한다
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthTokens refresh(String refreshToken) {
        RefreshTokenEntity saved = findByRawToken(refreshToken);
        OffsetDateTime now = OffsetDateTime.now(clock);
        // 조회 시점에 이미 폐기돼 있었는지, 폐기됐다면 언제 폐기됐는지를 UPDATE 전에 기억해 둔다
        boolean alreadyRevokedAtLoad = saved.isRevoked();
        OffsetDateTime revokedAt = saved.getUpdatedAt();

        // 이미 폐기된(교체된) 토큰이 다시 오면 탈취로 의심한다 (ADR 0006).
        if (refreshTokenRepository.revokeIfActive(saved.getId(), now) == 0) {
            // 다만 ① 조회 시점엔 안 폐기였는데 UPDATE가 막 졌다면(같은 쿠키를 쓰는 다른 탭이 동시에 먼저
            // 교체함), ② 이미 폐기였더라도 그 폐기가 유예 시간 안의 최근 일이라면, 둘 다 같은 사용자의
            // 다른 탭이 정상적으로 재발급받은 상황일 가능성이 커 전체 폐기 없이 거부만 한다
            boolean withinReuseGrace = !alreadyRevokedAtLoad
                    || (revokedAt != null && revokedAt.isAfter(now.minus(REUSE_GRACE)));
            if (!withinReuseGrace) {
                refreshTokenRepository.revokeAllByMemberId(saved.getMemberId(), now);
            }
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
        // findSummary()로 받아 여기서 예외를 던져, 없을 때 던지는 예외가 MemberServiceImpl의 자체
        // 트랜잭션 proxy가 아니라 이 메서드(= 호출한 refresh()/login()의 트랜잭션)에서 평가되게 한다.
        // 안 그러면 refresh()의 noRollbackFor가 적용되기 전에 내부 proxy가 먼저 rollbackOnly로
        // 표시해 버려 커밋 시 UnexpectedRollbackException(500)으로 바뀔 수 있다.
        MemberSummaryVo member = memberService.findSummary(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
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
