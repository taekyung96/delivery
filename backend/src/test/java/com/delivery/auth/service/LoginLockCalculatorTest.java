package com.delivery.auth.service;

import com.delivery.auth.service.LoginLockCalculator.Attempt;
import com.delivery.auth.service.LoginLockCalculator.LockState;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 5회 연속 실패 잠금 계산(S1, D1)의 순수 함수 LoginLockCalculator.evaluate를 Clock으로 고정한 시각 기준으로 검증한다.
 */
class LoginLockCalculatorTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-16T00:00:00Z"), ZoneOffset.UTC);

    private static OffsetDateTime now() {
        return OffsetDateTime.now(CLOCK);
    }

    private static Attempt failureAt(OffsetDateTime at) {
        return new Attempt(false, at);
    }

    private static Attempt successAt(OffsetDateTime at) {
        return new Attempt(true, at);
    }

    @Test
    void fewerThanFiveFailures_notLocked_countsConsecutiveFailures() {
        List<Attempt> attempts = List.of(
                failureAt(now().minusMinutes(3)),
                failureAt(now().minusMinutes(2)),
                failureAt(now().minusMinutes(1)));

        LockState state = LoginLockCalculator.evaluate(attempts, now());

        assertThat(state.consecutiveFailures()).isEqualTo(3);
        assertThat(state.lockedUntil()).isEmpty();
    }

    @Test
    void fiveConsecutiveFailures_withinThirtyMinutes_locked() {
        OffsetDateTime fifthFailureAt = now().minusMinutes(5);
        List<Attempt> attempts = List.of(
                failureAt(fifthFailureAt.minusMinutes(4)),
                failureAt(fifthFailureAt.minusMinutes(3)),
                failureAt(fifthFailureAt.minusMinutes(2)),
                failureAt(fifthFailureAt.minusMinutes(1)),
                failureAt(fifthFailureAt));

        LockState state = LoginLockCalculator.evaluate(attempts, now());

        assertThat(state.consecutiveFailures()).isEqualTo(5);
        assertThat(state.lockedUntil()).contains(fifthFailureAt.plusMinutes(30));
    }

    @Test
    void fiveConsecutiveFailures_moreThanThirtyMinutesAgo_notLocked() {
        OffsetDateTime fifthFailureAt = now().minusMinutes(31);
        List<Attempt> attempts = List.of(
                failureAt(fifthFailureAt.minusMinutes(4)),
                failureAt(fifthFailureAt.minusMinutes(3)),
                failureAt(fifthFailureAt.minusMinutes(2)),
                failureAt(fifthFailureAt.minusMinutes(1)),
                failureAt(fifthFailureAt));

        LockState state = LoginLockCalculator.evaluate(attempts, now());

        assertThat(state.lockedUntil()).isEmpty();
    }

    @Test
    void successResetsConsecutiveFailures() {
        List<Attempt> attempts = List.of(
                failureAt(now().minusMinutes(10)),
                failureAt(now().minusMinutes(9)),
                failureAt(now().minusMinutes(8)),
                failureAt(now().minusMinutes(7)),
                successAt(now().minusMinutes(6)),
                failureAt(now().minusMinutes(1)));

        LockState state = LoginLockCalculator.evaluate(attempts, now());

        // 성공 이후 실패가 1건뿐이라 5연속에 못 미쳐 잠기지 않는다
        assertThat(state.consecutiveFailures()).isEqualTo(1);
        assertThat(state.lockedUntil()).isEmpty();
    }

    @Test
    void attemptsDuringLock_doNotExtendLock() {
        // 5번째 실패로 잠긴 뒤 잠금 중에 2번 더 시도(실패로 기록)해도 해제 시각은 그대로여야 한다
        OffsetDateTime fifthFailureAt = now().minusMinutes(10);
        List<Attempt> attempts = List.of(
                failureAt(fifthFailureAt.minusMinutes(4)),
                failureAt(fifthFailureAt.minusMinutes(3)),
                failureAt(fifthFailureAt.minusMinutes(2)),
                failureAt(fifthFailureAt.minusMinutes(1)),
                failureAt(fifthFailureAt),
                failureAt(fifthFailureAt.plusMinutes(1)),
                failureAt(fifthFailureAt.plusMinutes(2)));

        LockState state = LoginLockCalculator.evaluate(attempts, now());

        assertThat(state.lockedUntil()).contains(fifthFailureAt.plusMinutes(30));
    }

    @Test
    void noAttempts_notLocked() {
        LockState state = LoginLockCalculator.evaluate(List.of(), now());

        assertThat(state.consecutiveFailures()).isZero();
        assertThat(state.lockedUntil()).isEmpty();
    }

    @Test
    void lockedUntil_exactlyThirtyMinutes_notLockedAtBoundary() {
        // now가 lockedUntil과 정확히 같은 순간이면 "now < lockedUntil"이 거짓이라 잠금이 아니다
        OffsetDateTime fifthFailureAt = now().minus(Duration.ofMinutes(30));
        List<Attempt> attempts = List.of(
                failureAt(fifthFailureAt.minusMinutes(4)),
                failureAt(fifthFailureAt.minusMinutes(3)),
                failureAt(fifthFailureAt.minusMinutes(2)),
                failureAt(fifthFailureAt.minusMinutes(1)),
                failureAt(fifthFailureAt));

        LockState state = LoginLockCalculator.evaluate(attempts, now());

        assertThat(state.lockedUntil()).isEmpty();
    }
}
