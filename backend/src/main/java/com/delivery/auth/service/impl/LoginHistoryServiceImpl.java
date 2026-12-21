package com.delivery.auth.service.impl;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import com.delivery.auth.repository.UserLoginHistoryRepository;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.LoginAttemptVo;
import com.delivery.auth.vo.LoginClientInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 로그인 시도 이력 기록·조회 구현. 기록 메서드는 REQUIRES_NEW로 별도 트랜잭션에서 커밋해,
 * 로그인 처리가 그 뒤에 예외를 던지거나 바깥 트랜잭션이 롤백돼도 이력은 남는다.
 */
@Service
@RequiredArgsConstructor
public class LoginHistoryServiceImpl implements LoginHistoryService {

    private final UserLoginHistoryRepository userLoginHistoryRepository;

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
                        UserLoginHistoryEntity.FAILURE_REASON_BAD_CREDENTIALS, at))
                .orElseGet(() -> userLoginHistoryRepository.countBadCredentials(userEmailHash, LoginType.EMAIL,
                        UserLoginHistoryEntity.FAILURE_REASON_BAD_CREDENTIALS));
    }

    @Override
    @Transactional(readOnly = true)
    public long countFailuresSince(Long userId, String failureReason, OffsetDateTime since) {
        return userLoginHistoryRepository.countByUserIdAndFailureReasonSince(userId, failureReason, since);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(Long userId, String userEmailHash, LoginType loginType, LoginClientInfo clientInfo,
                               OffsetDateTime at) {
        userLoginHistoryRepository.save(UserLoginHistoryEntity.success(
                userId, userEmailHash, loginType, clientInfo.clientIp(), clientInfo.userAgent(), at));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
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
}
