package com.delivery.auth.service.impl;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import com.delivery.auth.repository.UserLoginHistoryRepository;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.LoginAttemptVo;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.mapper.LoginHistoryMapper;
import com.delivery.auth.vo.LoginHistoryCountsVo;
import com.delivery.auth.vo.LoginHistoryItemResponseVo;
import com.delivery.auth.vo.LoginHistoryRowVo;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.IpUtils;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.DatePeriod;
import com.delivery.global.util.SqlUtils;
import com.delivery.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 로그인 시도 이력 기록·조회 구현.
 */
@Service
@RequiredArgsConstructor
public class LoginHistoryServiceImpl implements LoginHistoryService {

    /** 잠금에 세는 실패 사유. */
    private static final List<String> COUNTED_REASONS = List.of(
            UserLoginHistoryEntity.FAILURE_REASON_BAD_CREDENTIALS,
            UserLoginHistoryEntity.FAILURE_REASON_OTP_MISMATCH);
    /** IP별 제한에 세는 실패 사유. */
    private static final List<String> IP_COUNTED_REASONS = List.of(
            UserLoginHistoryEntity.FAILURE_REASON_BAD_CREDENTIALS,
            UserLoginHistoryEntity.FAILURE_REASON_OTP_MISMATCH,
            UserLoginHistoryEntity.FAILURE_REASON_LOCK_STARTED,
            UserLoginHistoryEntity.FAILURE_REASON_LOCKED);

    private final UserLoginHistoryRepository userLoginHistoryRepository;
    private final LoginHistoryMapper loginHistoryMapper;
    private final UserService userService;
    private final CryptoProperties cryptoProperties;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Optional<LoginResetPoint> findResetPoint(String userEmailHash) {
        List<UserLoginHistoryEntity> candidates = userLoginHistoryRepository.findResetPointCandidates(
                userEmailHash, LoginType.EMAIL, UserLoginHistoryEntity.FAILURE_REASON_LOCK_STARTED,
                PageRequest.of(0, 1));
        return candidates.stream().findFirst()
                .map(h -> new LoginResetPoint(
                        UserLoginHistoryEntity.FAILURE_REASON_LOCK_STARTED.equals(h.getFailureReason()),
                        h.getCreatedAt()));
    }

    @Override
    @Transactional(readOnly = true)
    public long countBadCredentialsSince(String userEmailHash, Optional<OffsetDateTime> resetPointAt) {
        return resetPointAt
                .map(at -> userLoginHistoryRepository.countBadCredentialsAfter(userEmailHash, LoginType.EMAIL,
                        COUNTED_REASONS, at))
                .orElseGet(() -> userLoginHistoryRepository.countBadCredentials(userEmailHash, LoginType.EMAIL,
                        COUNTED_REASONS));
    }

    @Override
    @Transactional(readOnly = true)
    public long countFailuresSince(Long userId, String failureReason, OffsetDateTime since) {
        return userLoginHistoryRepository.countByUserIdAndFailureReasonSince(userId, failureReason, since);
    }

    @Override
    @Transactional(readOnly = true)
    public long countIpFailuresSince(String clientIp, OffsetDateTime since) {
        if (!clientIp.contains(":")) {
            return userLoginHistoryRepository.countByClientIpAndFailureReasonInAndCreatedAtAfter(
                    clientIp, IP_COUNTED_REASONS, since);
        }
        // IPv6는 한 사람이 /64 안의 주소를 마음대로 바꿔 쓸 수 있어 합쳐 센다
        String network = IpUtils.normalizeRange(clientIp + "/64").orElse(clientIp);
        return userLoginHistoryRepository.findIpv6FailuresAfter(IP_COUNTED_REASONS, since).stream()
                .filter(ip -> IpUtils.contains(network, ip))
                .count();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockAttempts(String userEmailHash) {
        userLoginHistoryRepository.lockAttempts(userEmailHash);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(Long userId, String userEmailHash, LoginType loginType, LoginClientInfo clientInfo,
                               OffsetDateTime at) {
        userLoginHistoryRepository.save(UserLoginHistoryEntity.success(
                userId, userEmailHash, loginType, clientInfo.clientIp(), clientInfo.userAgent(), at));
    }

    @Override
    @Transactional
    public void recordFailure(Long userId, String userEmailHash, LoginType loginType, String failureReason,
                               LoginClientInfo clientInfo, OffsetDateTime at) {
        userLoginHistoryRepository.save(UserLoginHistoryEntity.failure(
                userId, userEmailHash, loginType, failureReason, clientInfo.clientIp(), clientInfo.userAgent(), at));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoginAttemptVo> findRecent(Long userId, int limit) {
        return userLoginHistoryRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, limit)).stream()
                .map(h -> new LoginAttemptVo(h.getCreatedAt(), h.isSuccess(), h.getFailureReason(), h.getClientIp()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<LoginHistoryItemResponseVo, LoginHistoryCountsVo> listForAdmin(AdminScope scope, String result, String q,
            LocalDate from, LocalDate to, int page) {
        Boolean success = parseResult(result);
        DatePeriod period = DatePeriod.of(from, to);
        String keyword = q == null ? "" : q.trim();
        String emailHash = keyword.contains("@") ? userService.hashEmail(keyword) : null;
        String nameLike = emailHash == null && !keyword.isEmpty() ? SqlUtils.containsPattern(keyword) : null;

        LoginHistoryCountsVo counts = loginHistoryMapper.countHistories(scope, emailHash, nameLike, period);
        long totalCount = success == null ? counts.all() : success ? counts.success() : counts.fail();
        int safePage = Math.max(page, 0);
        List<LoginHistoryItemResponseVo> items = loginHistoryMapper
                .findHistories(scope, success, emailHash, nameLike, period, (long) safePage * PageResponseVo.PAGE_SIZE,
                        PageResponseVo.PAGE_SIZE)
                .stream()
                .map(this::toItem)
                .toList();
        return PageResponseVo.of(items, safePage, totalCount, counts);
    }

    private static Boolean parseResult(String result) {
        if (result == null || result.isBlank()) {
            return null;
        }
        return switch (result) {
            case "SUCCESS" -> true;
            case "FAIL" -> false;
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT, "결과 값이 올바르지 않아요");
        };
    }

    private LoginHistoryItemResponseVo toItem(LoginHistoryRowVo row) {
        String email = row.userEmailEnc() == null
                ? null
                : CryptoUtils.decrypt(row.userEmailEnc(), cryptoProperties.encryptSecretKey());
        return new LoginHistoryItemResponseVo(row.historyId(), row.loginAt(), row.userName(),
                MaskingUtils.maskEmail(email), row.userRole(), row.loginType(), row.success(), row.failureReason(),
                MaskingUtils.maskIp(row.clientIp()));
    }

    @Override
    @Transactional
    public void deleteBefore(OffsetDateTime before) {
        userLoginHistoryRepository.deleteBefore(before);
    }
}
