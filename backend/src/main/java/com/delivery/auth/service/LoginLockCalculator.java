package com.delivery.auth.service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 이메일 로그인 잠금 계산 (S1, D1). DB·서비스에 의존하지 않는 순수 계산이라 단위 테스트로 경계를 검증한다.
 */
public final class LoginLockCalculator {

    private static final int FAILURE_THRESHOLD = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(30);

    private LoginLockCalculator() {
    }

    /**
     * 마지막 성공 이후 연속 실패가 5번째에 도달한 시각 + 30분을 잠금 해제 시각으로 본다. 그 뒤에 더 쌓이는
     * 실패(잠금 중 시도 포함)는 같은 연속 실패 줄에 속해 있어 잠금을 연장하지 않는다 — 5번째에 "처음" 도달한
     * 시각만 본다.
     *
     * @param attemptsOldestFirst 최근 시도 목록(오래된 순). 최대 10건이면 이 계산에 충분하다
     * @param now                 현재 시각
     * @return 연속 실패 수와(잠금 중이면) 잠금 해제 시각
     */
    public static LockState evaluate(List<Attempt> attemptsOldestFirst, OffsetDateTime now) {
        int consecutiveFailures = 0;
        OffsetDateTime triggeredAt = null;
        for (Attempt attempt : attemptsOldestFirst) {
            if (attempt.success()) {
                consecutiveFailures = 0;
                triggeredAt = null;
                continue;
            }
            consecutiveFailures++;
            if (consecutiveFailures == FAILURE_THRESHOLD) {
                triggeredAt = attempt.createdAt();
            }
        }
        if (triggeredAt == null) {
            return new LockState(consecutiveFailures, Optional.empty());
        }
        OffsetDateTime lockedUntil = triggeredAt.plus(LOCK_DURATION);
        return new LockState(consecutiveFailures, now.isBefore(lockedUntil) ? Optional.of(lockedUntil) : Optional.empty());
    }

    /** 로그인 시도 1건(잠금 계산에 필요한 성공 여부·시각만). */
    public record Attempt(boolean success, OffsetDateTime createdAt) {
    }

    /** 연속 실패 수와(잠금 중이면) 잠금 해제 시각. */
    public record LockState(int consecutiveFailures, Optional<OffsetDateTime> lockedUntil) {
    }
}
