package com.delivery.auth.service.impl;

import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import com.delivery.auth.entity.UserOtpEntity;
import com.delivery.auth.entity.UserOtpRecoveryCodeEntity;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.jwt.OtpPending;
import com.delivery.auth.repository.UserOtpRecoveryCodeRepository;
import com.delivery.auth.repository.UserOtpRepository;
import com.delivery.auth.service.AdminOtpService;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthOtpConfirmResult;
import com.delivery.auth.vo.AuthOtpSetupResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.TotpUtils;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.user.entity.UserRole;
import com.delivery.user.entity.UserStatus;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserAuthStatusVo;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.UserSummaryVo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;

/**
 * 운영자 2차 인증 구현. 코드·복구 코드 확인은 tb_user_otp 행 잠금 안에서 "잠금 여부 확인 → 비교 → 실패 기록"
 * 순서로 한다. 실패 기록은 REQUIRES_NEW라 예외로 이 트랜잭션이 롤백돼도 남는다.
 */
@Service
@RequiredArgsConstructor
public class AdminOtpServiceImpl implements AdminOtpService {

    private static final String ISSUER = "Delivery";
    private static final int RECOVERY_CODE_COUNT = 10;
    private static final int RECOVERY_CODE_LENGTH = 8;
    /** 헷갈리는 0·O·1·I·L을 뺀 글자 (T7). */
    private static final String RECOVERY_ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserOtpRepository userOtpRepository;
    private final UserOtpRecoveryCodeRepository recoveryCodeRepository;
    private final JwtProvider jwtProvider;
    private final UserService userService;
    private final AuthService authService;
    private final LoginLockPolicy loginLockPolicy;
    private final AdminAuditService adminAuditService;
    private final CryptoProperties cryptoProperties;
    private final IpAccessService ipAccessService;
    private final Clock clock;

    /** 잠근 행과 그 계정. */
    private record Account(UserOtpEntity userOtp, UserCredentialVo credential, String emailHash,
                           UserAuthStatusVo status, boolean recovery) {

        Long userId() {
            return userOtp.getUserId();
        }
    }

    @Override
    @Transactional
    public AuthTokens verify(String pendingToken, String code, LoginClientInfo clientInfo) {
        Account account = openPending(pendingToken, clientInfo);
        OffsetDateTime now = OffsetDateTime.now(clock);
        LoginLockPolicy.LockState lock = requireUnlocked(account, clientInfo, now);
        UserOtpEntity userOtp = account.userOtp();
        if (!userOtp.isRegistered()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        OptionalLong step = TotpUtils.matchStep(userOtp.getOtpSecret(), code, now.toInstant(),
                userOtp.getLastUsedStep());
        if (step.isEmpty()) {
            throw mismatch(account, clientInfo, lock, now);
        }
        userOtp.useStep(step.getAsLong());
        return authService.completeLogin(account.userId(), account.emailHash(), clientInfo);
    }

    @Override
    @Transactional
    public String recover(String pendingToken, String recoveryCode, LoginClientInfo clientInfo) {
        Account account = openPending(pendingToken, clientInfo);
        OffsetDateTime now = OffsetDateTime.now(clock);
        LoginLockPolicy.LockState lock = requireUnlocked(account, clientInfo, now);
        // 대소문자·하이픈·공백은 무시한다 (T7)
        String normalized = recoveryCode.replaceAll("[-\\s]", "").toUpperCase();
        UserOtpRecoveryCodeEntity saved = recoveryCodeRepository
                .findByUserIdAndRecoveryCodeHashAndUsedFalse(account.userId(), hash(account.userId(), normalized))
                .orElseThrow(() -> mismatch(account, clientInfo, lock, now));
        saved.use();
        adminAuditService.record(account.userId(), clientInfo.clientIp(), AuditAction.OTP_RECOVERY,
                userName(account.userId()), null);
        return jwtProvider.createOtpPendingToken(new OtpPending(account.userId(), true,
                account.userOtp().pendingStamp(account.status().credentialsChangedAt())));
    }

    @Override
    @Transactional
    public AuthOtpSetupResponseVo setup(String pendingToken, LoginClientInfo clientInfo) {
        Account account = openPending(pendingToken, clientInfo);
        return startSetup(account, clientInfo);
    }

    @Override
    @Transactional
    public AuthOtpConfirmResult confirmSetup(String pendingToken, String code, LoginClientInfo clientInfo) {
        Account account = openPending(pendingToken, clientInfo);
        List<String> codes = register(account, code, clientInfo);
        // 인증 앱이 바뀌면 다른 곳의 세션이 이어지지 않게 한다 (T9)
        authService.revokeAllTokens(account.userId());
        return new AuthOtpConfirmResult(codes,
                authService.completeLogin(account.userId(), account.emailHash(), clientInfo));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isRegistered(Long userId) {
        return userOtpRepository.findById(userId).map(UserOtpEntity::isRegistered).orElse(false);
    }

    @Override
    @Transactional
    public AuthOtpSetupResponseVo setupLoggedIn(Long userId, LoginClientInfo clientInfo) {
        userOtpRepository.insertIfAbsent(userId);
        return startSetup(open(userId, false), clientInfo);
    }

    @Override
    @Transactional
    public AuthOtpConfirmResult confirmLoggedIn(Long userId, String code, LoginClientInfo clientInfo) {
        return new AuthOtpConfirmResult(register(open(userId, false), code, clientInfo), null);
    }

    /** 임시 토큰을 확인하고 행을 잠근다. 쓸 때마다 계정 상태와 발급 뒤의 변경을 다시 본다. */
    private Account openPending(String pendingToken, LoginClientInfo clientInfo) {
        ipAccessService.requireAllowed(clientInfo.clientIp());
        OtpPending pending = jwtProvider.parseOtpPendingToken(pendingToken)
                .orElseThrow(() -> new BusinessException(ErrorCode.OTP_SESSION_EXPIRED));
        Account account = open(pending.userId(), pending.recovery());
        if (!account.userOtp().pendingStamp(account.status().credentialsChangedAt()).equals(pending.stamp())) {
            throw new BusinessException(ErrorCode.OTP_SESSION_EXPIRED);
        }
        return account;
    }

    private Account open(Long userId, boolean recovery) {
        UserOtpEntity userOtp;
        try {
            userOtp = userOtpRepository.findForUpdate(userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.OTP_SESSION_EXPIRED));
        } catch (PessimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.REQUEST_IN_PROGRESS);
        }
        UserCredentialVo credential = userService.findCredentialById(userId)
                .filter(found -> found.userRole() == UserRole.ADMIN && found.userStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(ErrorCode.OTP_SESSION_EXPIRED));
        UserAuthStatusVo status = userService.findAuthStatus(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.OTP_SESSION_EXPIRED));
        return new Account(userOtp, credential, userService.hashEmail(credential.userEmail()), status, recovery);
    }

    private LoginLockPolicy.LockState requireUnlocked(Account account, LoginClientInfo clientInfo,
                                                      OffsetDateTime now) {
        LoginLockPolicy.LockState lock = loginLockPolicy.state(account.emailHash(), now);
        if (lock.lockedUntil() != null) {
            throw loginLockPolicy.rejectLocked(account.userId(), account.emailHash(), clientInfo, lock, now);
        }
        return lock;
    }

    /** 실패를 남기고 응답할 예외를 만든다. 5번째면 잠금 예외를 바로 던진다. */
    private BusinessException mismatch(Account account, LoginClientInfo clientInfo, LoginLockPolicy.LockState lock,
                                       OffsetDateTime now) {
        int failureCount = loginLockPolicy.recordMiss(account.userId(), account.emailHash(),
                UserLoginHistoryEntity.FAILURE_REASON_OTP_MISMATCH, clientInfo, lock, now);
        return new BusinessException(ErrorCode.OTP_MISMATCH, Map.of("failureCount", failureCount));
    }

    // 이미 연결된 계정은 비밀번호만으로, 또는 로그인한 세션만으로 인증 앱을 바꿀 수 없다 (T8·T10)
    private static void requireReplaceable(Account account) {
        if (account.userOtp().isRegistered() && !account.recovery()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private AuthOtpSetupResponseVo startSetup(Account account, LoginClientInfo clientInfo) {
        requireUnlocked(account, clientInfo, OffsetDateTime.now(clock));
        requireReplaceable(account);
        String secret = TotpUtils.generateSecret();
        account.userOtp().startSetup(secret);
        String label = UriUtils.encodePathSegment(userName(account.userId()), StandardCharsets.UTF_8);
        String uri = "otpauth://totp/" + ISSUER + ":" + label + "?secret=" + secret + "&issuer=" + ISSUER
                + "&algorithm=SHA1&digits=6&period=30";
        return new AuthOtpSetupResponseVo(uri, secret);
    }

    /** 새 비밀키의 코드를 확인하고 연결을 바꾼 뒤, 이전 복구 코드를 지우고 새 코드를 돌려준다 (T9). */
    private List<String> register(Account account, String code, LoginClientInfo clientInfo) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        LoginLockPolicy.LockState lock = requireUnlocked(account, clientInfo, now);
        requireReplaceable(account);
        UserOtpEntity userOtp = account.userOtp();
        if (userOtp.getPendingSecret() == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "연결을 처음부터 다시 해 주세요");
        }
        OptionalLong step = TotpUtils.matchStep(userOtp.getPendingSecret(), code, now.toInstant(), null);
        if (step.isEmpty()) {
            throw mismatch(account, clientInfo, lock, now);
        }
        userOtp.completeSetup(step.getAsLong(), now);

        Set<String> codes = new LinkedHashSet<>();
        while (codes.size() < RECOVERY_CODE_COUNT) {
            codes.add(randomRecoveryCode());
        }
        recoveryCodeRepository.deleteAllByUserId(account.userId());
        recoveryCodeRepository.saveAll(codes.stream()
                .map(value -> UserOtpRecoveryCodeEntity.issue(account.userId(), hash(account.userId(), value)))
                .toList());
        adminAuditService.record(account.userId(), clientInfo.clientIp(), AuditAction.OTP_REGISTER,
                userName(account.userId()), null);
        int half = RECOVERY_CODE_LENGTH / 2;
        return codes.stream().map(value -> value.substring(0, half) + "-" + value.substring(half)).toList();
    }

    private static String randomRecoveryCode() {
        StringBuilder code = new StringBuilder(RECOVERY_CODE_LENGTH);
        for (int i = 0; i < RECOVERY_CODE_LENGTH; i++) {
            code.append(RECOVERY_ALPHABET.charAt(SECURE_RANDOM.nextInt(RECOVERY_ALPHABET.length())));
        }
        return code.toString();
    }

    private String hash(Long userId, String normalizedCode) {
        return CryptoUtils.hmac("otp-recovery:" + userId + ":" + normalizedCode, cryptoProperties.hmacKeyBytes());
    }

    private String userName(Long userId) {
        return userService.findSummary(userId).map(UserSummaryVo::userName)
                .orElseThrow(() -> new BusinessException(ErrorCode.OTP_SESSION_EXPIRED));
    }
}
