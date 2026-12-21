package com.delivery.user.vo;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 로그인 직후 비밀번호 변경 필요 사유 계산 (S2·S3): INITIAL이 EXPIRED보다 우선하는지, 90일 경계값을 확인한다.
 */
class PasswordChangeReasonTest {

    private static final OffsetDateTime NOW = OffsetDateTime.of(2026, 12, 17, 0, 0, 0, 0, ZoneOffset.UTC);

    @Test
    void changeRequired_returnsInitial_regardlessOfPasswordAge() {
        assertThat(PasswordChangeReason.of(true, NOW, NOW)).isEqualTo(PasswordChangeReason.INITIAL);
    }

    @Test
    void changeRequired_true_beatsExpired() {
        // 둘 다 해당하면(최초 변경 필수 + 90일도 지남) INITIAL이 우선한다
        assertThat(PasswordChangeReason.of(true, NOW.minusDays(200), NOW)).isEqualTo(PasswordChangeReason.INITIAL);
    }

    @Test
    void passwordChangedAtNull_treatedAsExpired() {
        assertThat(PasswordChangeReason.of(false, null, NOW)).isEqualTo(PasswordChangeReason.EXPIRED);
    }

    @Test
    void changed89DaysAgo_notExpired() {
        assertThat(PasswordChangeReason.of(false, NOW.minusDays(89), NOW)).isNull();
    }

    @Test
    void changed90DaysAgo_boundary_notYetExpired() {
        // "90일이 지나면" 만료 — 정확히 90일째는 아직 지난 게 아니므로 통과
        assertThat(PasswordChangeReason.of(false, NOW.minusDays(90), NOW)).isNull();
    }

    @Test
    void changed91DaysAgo_expired() {
        assertThat(PasswordChangeReason.of(false, NOW.minusDays(91), NOW)).isEqualTo(PasswordChangeReason.EXPIRED);
    }

    @Test
    void changedToday_noChangeNeeded() {
        assertThat(PasswordChangeReason.of(false, NOW, NOW)).isNull();
    }
}
