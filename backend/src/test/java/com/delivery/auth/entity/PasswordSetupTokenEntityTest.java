package com.delivery.auth.entity;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 비밀번호 설정 토큰의 1시간 유효 시간 경계(S6, 2026-12-16 추가 결정)와 1회용 처리를 확인한다.
 */
class PasswordSetupTokenEntityTest {

    @Test
    void isExpired_boundary_59m59sValid_60mInvalid() {
        OffsetDateTime issuedAt = OffsetDateTime.parse("2026-12-17T00:00:00Z");
        PasswordSetupTokenEntity token = PasswordSetupTokenEntity.issue(1L, "hash", issuedAt.plusHours(1));

        assertThat(token.isExpired(issuedAt.plusMinutes(59).plusSeconds(59))).isFalse();
        assertThat(token.isExpired(issuedAt.plusHours(1))).isTrue();
    }

    @Test
    void markUsed_setsUsedTrue() {
        PasswordSetupTokenEntity token = PasswordSetupTokenEntity.issue(1L, "hash", OffsetDateTime.now());

        assertThat(token.isUsed()).isFalse();
        token.markUsed();
        assertThat(token.isUsed()).isTrue();
    }
}
