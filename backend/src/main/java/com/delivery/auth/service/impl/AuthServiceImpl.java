package com.delivery.auth.service.impl;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.PasswordSetupTokenEntity;
import com.delivery.auth.entity.RefreshTokenEntity;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import com.delivery.auth.entity.UserOtpEntity;
import com.delivery.auth.jwt.JwtProperties;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.jwt.OtpPending;
import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.repository.PasswordSetupTokenRepository;
import com.delivery.auth.repository.RefreshTokenRepository;
import com.delivery.auth.repository.UserOtpRepository;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.AuthActivityResult;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthPasswordSetupInfoResponseVo;
import com.delivery.auth.vo.AuthPasswordSetupResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.vo.LoginResult;
import com.delivery.auth.vo.OtpStep;
import com.delivery.auth.vo.PasswordSetupTokenVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.user.entity.UserRole;
import com.delivery.user.entity.UserStatus;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.PasswordChangeReason;
import com.delivery.user.vo.UserAuthStatusVo;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.UserSummaryVo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 이메일 로그인·간편 로그인·재발급·로그아웃 구현 (ADR 0006, 0016, 로그인 보안 계획 S1·S5·D1·D2·D6).
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final int SETUP_TOKEN_BYTES = 32;
    /** 화면이 사용 일시를 최대 1분 늦게 알리므로 서버의 자동 로그아웃 기준에 더하는 여유. */
    private static final Duration IDLE_GRACE = Duration.ofMinutes(2);
    /** 설정 링크 유효 시간 (S6, 2026-12-16 추가 결정 — 1시간). */
    private static final Duration SETUP_TOKEN_TTL = Duration.ofHours(1);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    /**
     * 같은 Refresh 토큰이 이미 교체된 직후(유예 시간 안)에 다시 오면 다른 탭의 정상 재발급으로 보고
     * 전체 폐기 없이 거부만 한다. 모든 탭이 같은 쿠키를 공유해 Access 토큰이 동시에 만료되면
     * 여러 탭이 같은 Refresh 토큰으로 동시에 재발급을 시도할 수 있기 때문이다.
     */
    private static final Duration REUSE_GRACE = Duration.ofSeconds(10);
    /** 이 횟수부터 "N번 틀렸어요" 안내를 응답에 싣는다 (D2). */
    private static final int FAILURE_COUNT_NOTICE_THRESHOLD = 3;
    /**
     * 비밀번호 변경 API(POST /api/auth/password)에서 현재 비밀번호를 이 횟수만큼 틀리면(보안 리뷰 — 탈취한
     * 세션 쿠키로 로그인 잠금을 우회해 현재 비밀번호를 대입하는 공격 차단) 토큰을 즉시 무효화한다.
     */
    private static final int PASSWORD_CHANGE_MISMATCH_THRESHOLD = 5;
    private static final Duration PASSWORD_CHANGE_MISMATCH_WINDOW = Duration.ofMinutes(30);

    private final UserService userService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordSetupTokenRepository passwordSetupTokenRepository;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final LoginHistoryService loginHistoryService;
    private final LoginLockPolicy loginLockPolicy;
    private final LoginIpLimiter loginIpLimiter;
    private final SystemSettingService systemSettingService;
    private final UserOtpRepository userOtpRepository;
    private final IpAccessService ipAccessService;
    /** 없는 이메일로 로그인할 때 비교에 쓰는 해시. 실제 계정 비교와 걸리는 시간을 맞추기 위한 값이다. */
    private final String dummyPasswordHash;

    public AuthServiceImpl(UserService userService, RefreshTokenRepository refreshTokenRepository,
                           PasswordSetupTokenRepository passwordSetupTokenRepository, JwtProvider jwtProvider,
                           JwtProperties jwtProperties, PasswordEncoder passwordEncoder, Clock clock,
                           LoginHistoryService loginHistoryService, LoginLockPolicy loginLockPolicy,
                           LoginIpLimiter loginIpLimiter,
                           SystemSettingService systemSettingService, UserOtpRepository userOtpRepository,
                           IpAccessService ipAccessService) {
        this.userService = userService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordSetupTokenRepository = passwordSetupTokenRepository;
        this.jwtProvider = jwtProvider;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.loginHistoryService = loginHistoryService;
        this.loginLockPolicy = loginLockPolicy;
        this.loginIpLimiter = loginIpLimiter;
        this.systemSettingService = systemSettingService;
        this.userOtpRepository = userOtpRepository;
        this.ipAccessService = ipAccessService;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    // 비밀번호 비교(BCrypt) 중에는 DB 커넥션을 쥐고 있지 않도록 트랜잭션을 걸지 않는다.
    // findCredentialByEmail·issueTokens·loginHistoryService의 기록은 각자 자기 트랜잭션에서 실행된다.
    @Override
    public LoginResult login(AuthLoginRequestVo request, LoginClientInfo clientInfo) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        loginIpLimiter.requireWithinLimit(clientInfo.clientIp(), now);
        String userEmailHash = userService.hashEmail(request.email());
        Optional<UserCredentialVo> credential = userService.findCredentialByEmail(request.email());
        Long userId = credential.map(UserCredentialVo::userId).orElse(null);

        LoginLockPolicy.LockState lock = loginLockPolicy.state(userEmailHash, now);
        if (lock.lockedUntil() != null) {
            // 잠금 중에도 맞는 비밀번호를 거부해야 하므로 실제 비교 없이, 응답 시간만 맞추려고 더미 해시와 비교한다
            passwordEncoder.matches(request.password(), dummyPasswordHash);
            throw loginLockPolicy.rejectLocked(userId, userEmailHash, clientInfo, lock, now);
        }

        // 없는 이메일도 BCrypt 비교를 한 번 해서, 응답 시간 차이로 가입 여부를 알 수 없게 한다
        String encodedPassword = credential.map(UserCredentialVo::encodedPassword).orElse(dummyPasswordHash);
        boolean matches = passwordEncoder.matches(request.password(), encodedPassword);
        if (credential.isEmpty() || !matches) {
            throw failedException(loginLockPolicy.recordMiss(userId, userEmailHash,
                    UserLoginHistoryEntity.FAILURE_REASON_BAD_CREDENTIALS, clientInfo, now));
        }
        loginLockPolicy.requireStillUnlocked(userId, userEmailHash, clientInfo, now);

        // 비밀번호가 맞을 때만 계정 상태를 본다 — 틀린 비밀번호는 정지 여부와 무관하게 일반 실패로 처리해
        // 계정이 정지됐다는 사실 자체를 숨긴다 (A1, 시안 O1-3)
        if (credential.get().userStatus() == UserStatus.SUSPENDED) {
            loginHistoryService.recordFailure(userId, userEmailHash, LoginType.EMAIL,
                    UserLoginHistoryEntity.FAILURE_REASON_SUSPENDED, clientInfo, now);
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }

        // 정지 여부와 같은 이유로 비밀번호가 맞을 때만 접속 IP를 본다 (ADR 0045)
        if (credential.get().userRole() == UserRole.ADMIN) {
            requireAllowedIp(userId, userEmailHash, clientInfo, now);
        }

        // 2차 인증 대상은 여기서 로그인 성공이 아니다 — 이력·마지막 로그인·토큰 없이 임시 토큰만 준다 (T5)
        if (credential.get().userRole() == UserRole.ADMIN
                && systemSettingService.isOn(SystemSettingKey.ADMIN_OTP_ENABLED)) {
            return requireOtp(userId);
        }
        return LoginResult.completed(completeLogin(userId, userEmailHash, clientInfo));
    }

    /** 허용하지 않은 IP면 이력을 남기고 거절한다. */
    private void requireAllowedIp(Long userId, String userEmailHash, LoginClientInfo clientInfo, OffsetDateTime now) {
        try {
            ipAccessService.requireAllowed(clientInfo.clientIp());
        } catch (BusinessException e) {
            loginHistoryService.recordFailure(userId, userEmailHash, LoginType.EMAIL,
                    UserLoginHistoryEntity.FAILURE_REASON_IP_BLOCKED, clientInfo, now);
            throw e;
        }
    }

    private LoginResult requireOtp(Long userId) {
        userOtpRepository.insertIfAbsent(userId);
        UserOtpEntity userOtp = userOtpRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException("2차 인증 행이 없어요"));
        OffsetDateTime credentialsChangedAt = userService.findAuthStatus(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED))
                .credentialsChangedAt();
        String token = jwtProvider.createOtpPendingToken(
                new OtpPending(userId, false, userOtp.pendingStamp(credentialsChangedAt)));
        return LoginResult.otpRequired(userOtp.isRegistered() ? OtpStep.CODE : OtpStep.SETUP, token);
    }

    @Override
    public AuthTokens completeLogin(Long userId, String userEmailHash, LoginClientInfo clientInfo) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        loginHistoryService.recordSuccess(userId, userEmailHash, LoginType.EMAIL, clientInfo, now);
        userService.updateLastLoginAt(userId, now);
        return startSession(userId);
    }

    private BusinessException failedException(int consecutiveFailures) {
        if (consecutiveFailures >= FAILURE_COUNT_NOTICE_THRESHOLD) {
            return new BusinessException(ErrorCode.LOGIN_FAILED, Map.of("failureCount", consecutiveFailures));
        }
        return new BusinessException(ErrorCode.LOGIN_FAILED);
    }

    // findUserIdBySocial·registerSocialCustomer·issueTokens·loginHistoryService의 기록은 각자 자기
    // 트랜잭션에서 실행된다. 로그인과 같은 이유로 이 메서드 자체는 트랜잭션을 걸지 않는다.
    @Override
    public AuthTokens loginSocial(OAuthUserInfo info, LoginClientInfo clientInfo) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Long userId = userService.findUserIdBySocial(info.provider(), info.providerUserId())
                .orElseGet(() -> registerSocialUser(info));
        // 정지된 손님은 로그인시키지 않는다 (A1) — 호출하는 쪽(OAuth2LoginSuccessHandler)이 실패 리다이렉트로 처리한다
        if (!userService.findAuthStatus(userId).map(UserAuthStatusVo::active).orElse(false)) {
            loginHistoryService.recordFailure(userId, null, LoginType.valueOf(info.provider().name()),
                    UserLoginHistoryEntity.FAILURE_REASON_SUSPENDED, clientInfo, now);
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }
        // 간편 로그인은 비밀번호가 없어 잠금 대상이 아니다 — 성공 이력과 마지막 로그인 일시만 남긴다 (D6)
        loginHistoryService.recordSuccess(userId, null, LoginType.valueOf(info.provider().name()), clientInfo, now);
        userService.updateLastLoginAt(userId, now);
        return startSession(userId);
    }

    /** 같은 제공자 계정으로 동시에 첫 로그인하면 tb_social_account 유니크 제약을 위반할 수 있어 다시 조회한다. */
    private Long registerSocialUser(OAuthUserInfo info) {
        try {
            return userService.registerSocialCustomer(info.provider(), info.providerUserId(), info.userName());
        } catch (DataIntegrityViolationException e) {
            return userService.findUserIdBySocial(info.provider(), info.providerUserId())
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
        if (refreshTokenRepository.revokeIfActive(saved.getRefreshTokenId(), now) == 0) {
            // 다만 ① 조회 시점엔 안 폐기였는데 UPDATE가 막 졌다면(같은 쿠키를 쓰는 다른 탭이 동시에 먼저
            // 교체함), ② 이미 폐기였더라도 그 폐기가 유예 시간 안의 최근 일이라면, 둘 다 같은 사용자의
            // 다른 탭이 정상적으로 재발급받은 상황일 가능성이 커 전체 폐기 없이 거부만 한다
            boolean withinReuseGrace = !alreadyRevokedAtLoad
                    || (revokedAt != null && revokedAt.isAfter(now.minus(REUSE_GRACE)));
            if (!withinReuseGrace) {
                refreshTokenRepository.revokeAllByUserId(saved.getUserId(), now);
            }
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        if (saved.isExpired(now)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        // 정지된 회원은 재발급도 거부한다 (A2) — 정지 시 Refresh 토큰을 전부 폐기하므로 보통 위의 재사용 감지에서
        // 이미 걸리지만, 방어적으로 한 번 더 본다
        if (!userService.findAuthStatus(saved.getUserId()).map(UserAuthStatusVo::active).orElse(false)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        // 위의 UPDATE가 행을 잠근 뒤에 다시 읽는다 — 조회와 폐기 사이에 들어온 활동 알림을 놓치지 않는다
        RefreshTokenEntity current = refreshTokenRepository.findById(saved.getRefreshTokenId()).orElseThrow();
        return issueTokens(loadSummary(current.getUserId()), current.getLastActiveAt(), current.isPasswordExpired());
    }

    @Override
    @Transactional
    public AuthActivityResult recordActivity(Long userId, String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        int idleMinutes = systemSettingService.getInt(SystemSettingKey.ADMIN_IDLE_MINUTES);
        Duration limit = Duration.ofMinutes(idleMinutes).plus(IDLE_GRACE);
        String tokenHash = CryptoUtils.sha256Hex(refreshToken);
        if (refreshTokenRepository.touchIfActive(tokenHash, userId, now, now.minus(limit)) == 0) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        RefreshTokenEntity session = findByRawToken(refreshToken);
        UserSummaryVo user = loadSummary(userId);
        Duration ttl = shorter(jwtProperties.accessTokenTtl(), limit);
        String accessToken = jwtProvider.createAccessToken(userId, user.userRole(),
                passwordChangeRequired(user, session.isPasswordExpired()), ttl);
        return new AuthActivityResult(accessToken, ttl, idleMinutes);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(refreshToken))
                .ifPresent(token -> refreshTokenRepository.revokeIfActive(token.getRefreshTokenId(), OffsetDateTime.now(clock)));
    }

    // login()과 같은 이유로 이 메서드 자체는 트랜잭션을 걸지 않는다 — 현재 비밀번호 불일치 임계치 초과 시
    // 토큰을 무효화한 "다음"에 예외를 던져야 하는데, 메서드 전체를 트랜잭션으로 묶으면 그 예외(RuntimeException)
    // 때문에 바깥 트랜잭션이 롤백되면서 방금 한 무효화까지 함께 취소돼 버린다. changePasswordChecked·
    // revokeAllByUserId·issueTokens는 각자 자기 트랜잭션(또는 리포지터리 메서드 자체 트랜잭션)에서 커밋된다.
    @Override
    public AuthTokens changePassword(Long userId, String currentPassword, String newPassword,
                                      LoginClientInfo clientInfo) {
        UserCredentialVo credential = userService.findCredentialById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        if (credential.userRole() == UserRole.ADMIN) {
            ipAccessService.requireAllowed(clientInfo.clientIp());
        }
        if (!passwordEncoder.matches(currentPassword, credential.encodedPassword())) {
            rejectCurrentPasswordMismatch(userId, credential.userEmail(), clientInfo);
        }
        if (passwordEncoder.matches(newPassword, credential.encodedPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_SAME_AS_CURRENT);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        // 정책 검사(S4·A4)·재사용 금지(A3)·반영은 UserService와 공유한다 — 비밀번호 설정(Task3)도 같은 메서드를 쓴다
        userService.changePasswordChecked(userId, newPassword, now);
        // 이 요청의 세션을 포함해 기존에 발급된 모든 세션을 끊는다 — 곧바로 아래에서 새 토큰을 다시 내준다 (A2)
        refreshTokenRepository.revokeAllByUserId(userId, now);
        return startSession(userId);
    }

    /**
     * 현재 비밀번호 불일치를 로그인 이력에 남긴다(로그인 잠금 D1과는 별개의 userId 기준 시간 창 계수).
     * 탈취한 세션 쿠키로 이 API를 반복 호출해 로그인 잠금을 우회하며 현재 비밀번호를 대입해 보는 공격을
     * 막기 위해, 최근 30분 안에 5번째 불일치면 비밀번호는 그대로 두고 토큰만 즉시 무효화한다 — 성공한
     * 비밀번호 변경·로그인으로 리셋하지 않는 단순 시간 창이다. 항상 예외를 던진다.
     */
    private void rejectCurrentPasswordMismatch(Long userId, String userEmail, LoginClientInfo clientInfo) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        String userEmailHash = userService.hashEmail(userEmail);
        loginHistoryService.recordFailure(userId, userEmailHash, LoginType.EMAIL,
                UserLoginHistoryEntity.FAILURE_REASON_PASSWORD_CHANGE_MISMATCH, clientInfo, now);
        long mismatches = loginHistoryService.countFailuresSince(userId,
                UserLoginHistoryEntity.FAILURE_REASON_PASSWORD_CHANGE_MISMATCH,
                now.minus(PASSWORD_CHANGE_MISMATCH_WINDOW));
        if (mismatches >= PASSWORD_CHANGE_MISMATCH_THRESHOLD) {
            userService.invalidateCredentials(userId, now);
            refreshTokenRepository.revokeAllByUserId(userId, now);
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        throw new BusinessException(ErrorCode.CURRENT_PASSWORD_MISMATCH);
    }

    @Override
    @Transactional
    public void revokeAllTokens(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId, OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public PasswordSetupTokenVo issuePasswordSetupToken(Long userId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        // 새로 발급하기 전, 그 회원의 기존 미사용 토큰은 모두 사용 처리한다 (S6)
        passwordSetupTokenRepository.invalidateActiveTokensForUser(userId, now);
        String rawToken = generateSetupToken();
        OffsetDateTime expiresAt = now.plus(SETUP_TOKEN_TTL);
        passwordSetupTokenRepository.save(
                PasswordSetupTokenEntity.issue(userId, CryptoUtils.sha256Hex(rawToken), expiresAt));
        return new PasswordSetupTokenVo(rawToken, expiresAt);
    }

    @Override
    public AuthPasswordSetupInfoResponseVo getPasswordSetupInfo(String rawToken) {
        PasswordSetupTokenEntity token = validateSetupToken(rawToken, OffsetDateTime.now(clock));
        String userName = userService.findSummary(token.getUserId())
                .map(UserSummaryVo::userName)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SETUP_TOKEN));
        return new AuthPasswordSetupInfoResponseVo(userName, token.getExpiresAt());
    }

    @Override
    @Transactional
    public AuthPasswordSetupResponseVo completePasswordSetup(String rawToken, String newPassword) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        PasswordSetupTokenEntity token = validateSetupToken(rawToken, now);
        String userName = userService.findSummary(token.getUserId())
                .map(UserSummaryVo::userName)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SETUP_TOKEN));
        userService.changePasswordChecked(token.getUserId(), newPassword, now);
        token.markUsed();
        // 로그인시키지 않는다 — 혹시 모를 탈취·오발송에 대비해 그 회원의 모든 세션은 끊어 둔다
        refreshTokenRepository.revokeAllByUserId(token.getUserId(), now);
        return new AuthPasswordSetupResponseVo(userName);
    }

    /** 모르는 토큰·만료·사용됨을 모두 같은 오류(INVALID_SETUP_TOKEN)로 던진다 — 어느 쪽인지 알리지 않는다. */
    private PasswordSetupTokenEntity validateSetupToken(String rawToken, OffsetDateTime now) {
        PasswordSetupTokenEntity token = passwordSetupTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(rawToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SETUP_TOKEN));
        if (token.isUsed() || token.isExpired(now)) {
            throw new BusinessException(ErrorCode.INVALID_SETUP_TOKEN);
        }
        return token;
    }

    /** 32바이트 무작위 값(base64url). Refresh 토큰과 같은 방식으로 DB 조회용 불투명 토큰을 만든다. */
    private String generateSetupToken() {
        byte[] bytes = new byte[SETUP_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private RefreshTokenEntity findByRawToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return refreshTokenRepository.findByTokenHash(CryptoUtils.sha256Hex(refreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
    }

    /** 새 로그인. 사용 일시는 지금이고, 비밀번호 만료는 이때의 상태로 정한다. */
    private AuthTokens startSession(Long userId) {
        UserSummaryVo user = loadSummary(userId);
        return issueTokens(user, OffsetDateTime.now(clock),
                user.passwordChangeReason() == PasswordChangeReason.EXPIRED);
    }

    // findSummary()로 받아 여기서 예외를 던져, 없을 때 던지는 예외가 UserServiceImpl의 자체
    // 트랜잭션 proxy가 아니라 호출한 refresh()/login()의 트랜잭션에서 평가되게 한다.
    // 안 그러면 refresh()의 noRollbackFor가 적용되기 전에 내부 proxy가 먼저 rollbackOnly로
    // 표시해 버려 커밋 시 UnexpectedRollbackException(500)으로 바뀔 수 있다.
    private UserSummaryVo loadSummary(Long userId) {
        return userService.findSummary(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }

    /** 처음 받은 비밀번호이거나, 로그인할 때 이미 만료돼 있던 세션만 막는다 (90일이 로그인 중에 지나면 안 막는다). */
    private boolean passwordChangeRequired(UserSummaryVo user, boolean sessionExpired) {
        return user.passwordChangeReason() == PasswordChangeReason.INITIAL || sessionExpired;
    }

    private AuthTokens issueTokens(UserSummaryVo user, OffsetDateTime lastActiveAt, boolean passwordExpired) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Duration accessTtl = jwtProperties.accessTokenTtl();
        if (user.userRole() == UserRole.ADMIN) {
            // Access 토큰이 자동 로그아웃 시각을 넘겨 살지 않게 한다 — 요청마다 DB를 보지 않아도 막힌다
            Duration remaining = Duration.between(now, lastActiveAt
                    .plusMinutes(systemSettingService.getInt(SystemSettingKey.ADMIN_IDLE_MINUTES))
                    .plus(IDLE_GRACE));
            if (!remaining.isPositive()) {
                throw new BusinessException(ErrorCode.SESSION_IDLE);
            }
            accessTtl = shorter(accessTtl, remaining);
        }
        String refreshToken = generateRefreshToken();
        refreshTokenRepository.save(RefreshTokenEntity.issue(user.userId(), CryptoUtils.sha256Hex(refreshToken),
                now.plus(jwtProperties.refreshTokenTtl()), lastActiveAt, passwordExpired));
        boolean required = passwordChangeRequired(user, passwordExpired);
        String accessToken = jwtProvider.createAccessToken(user.userId(), user.userRole(), required, accessTtl);
        return new AuthTokens(accessToken, refreshToken, accessTtl, user.blockingOnly(required));
    }

    private static Duration shorter(Duration a, Duration b) {
        return a.compareTo(b) <= 0 ? a : b;
    }

    /** 32바이트 무작위 값(base64url). JWT가 아니라 DB 조회용 불투명 토큰이다. */
    private String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    @Transactional
    public void deleteExpiredTokens() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        refreshTokenRepository.deleteExpired(now);
        passwordSetupTokenRepository.deleteExpired(now);
    }
}
