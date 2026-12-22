package com.delivery.auth.service.impl;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.service.LoginHistoryService.LoginResetPoint;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

/**
 * 로그인 잠금 계산(S1, D1). 비밀번호와 2차 인증 코드(T6)가 같은 규칙과 같은 횟수를 쓴다.
 */
@Component
@RequiredArgsConstructor
class LoginLockPolicy {

    /** 이 연속 실패 수에 도달하면 잠근다 (S1). */
    private static final int FAILURE_THRESHOLD = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(30);

    private final LoginHistoryService loginHistoryService;

    /**
     * 잠금 상태. lockedUntil이 있으면 지금 잠겨 있다.
     *
     * @param resetPointAt 실패 수를 세기 시작하는 시각
     */
    record LockState(Optional<OffsetDateTime> resetPointAt, OffsetDateTime lockedUntil) {
    }

    // 잠금 계산(S1, D1, 보안 리뷰 반영): "기준점"은 이 이메일 해시의 가장 최근 성공 또는 LOCK_STARTED
    // 행이다. 기준점 이후의 실패(BAD_CREDENTIALS·OTP_MISMATCH) 수만 세므로 창(최근 N건) 밖으로 실패가 밀려날
    // 일이 없고, 잠금 중 시도(LOCKED 행)는 기준점도 되지 않고 수에도 안 들어가 아무리 많이 시도해도(홍수 공격)
    // 해제 시각이 늘어나거나 계산이 흐트러지지 않는다. 기준점이 LOCK_STARTED면 그 시각 + 30분까지
    // 잠금이고, 그 시각이 지나면 성공 없이도 다음 실패부터 다시 0부터 세어 5번 틀리면 또 잠긴다.
    LockState state(String userEmailHash, OffsetDateTime now) {
        Optional<LoginResetPoint> resetPoint = loginHistoryService.findResetPoint(userEmailHash);
        OffsetDateTime lockedUntil = resetPoint
                .filter(LoginResetPoint::lockStarted)
                .map(point -> point.at().plus(LOCK_DURATION))
                .filter(now::isBefore)
                .orElse(null);
        return new LockState(resetPoint.map(LoginResetPoint::at), lockedUntil);
    }

    /** 잠금 중 시도를 남기고 잠금 예외를 만든다. */
    BusinessException rejectLocked(Long userId, String userEmailHash, LoginClientInfo clientInfo, LockState state,
                                   OffsetDateTime now) {
        loginHistoryService.recordFailure(userId, userEmailHash, LoginType.EMAIL,
                UserLoginHistoryEntity.FAILURE_REASON_LOCKED, clientInfo, now);
        return locked(state.lockedUntil());
    }

    /**
     * 실패 1건을 남기고 누적 횟수를 돌려준다. 5번째면 잠금을 시작하고 예외를 던진다.
     *
     * @param reason BAD_CREDENTIALS | OTP_MISMATCH
     */
    int recordMiss(Long userId, String userEmailHash, String reason, LoginClientInfo clientInfo, LockState state,
                   OffsetDateTime now) {
        int failureCount = (int) loginHistoryService.countBadCredentialsSince(userEmailHash, state.resetPointAt()) + 1;
        if (failureCount >= FAILURE_THRESHOLD) {
            // 이번 실패가 5번째 — 이 행 자체가 다음 잠금 계산의 새 기준점이 된다
            loginHistoryService.recordFailure(userId, userEmailHash, LoginType.EMAIL,
                    UserLoginHistoryEntity.FAILURE_REASON_LOCK_STARTED, clientInfo, now);
            throw locked(now.plus(LOCK_DURATION));
        }
        loginHistoryService.recordFailure(userId, userEmailHash, LoginType.EMAIL, reason, clientInfo, now);
        return failureCount;
    }

    private static BusinessException locked(OffsetDateTime lockedUntil) {
        return new BusinessException(ErrorCode.LOGIN_LOCKED, Map.of("lockedUntil", lockedUntil));
    }
}
