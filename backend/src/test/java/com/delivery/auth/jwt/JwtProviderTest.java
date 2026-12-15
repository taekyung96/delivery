package com.delivery.auth.jwt;

import com.delivery.member.entity.MemberRole;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Access 토큰 발급·검증: 정상, 만료, 다른 키, 형식 오류.
 */
class JwtProviderTest {

    private static String randomSecret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final String secret = randomSecret();
    private final JwtProperties properties = new JwtProperties(secret, Duration.ofMinutes(30), Duration.ofDays(14));

    @Test
    void createThenParse_returnsMember() {
        JwtProvider provider = new JwtProvider(properties, Clock.systemUTC());

        String token = provider.createAccessToken(7L, MemberRole.OWNER);

        assertThat(provider.parse(token)).contains(new AuthMember(7L, MemberRole.OWNER));
    }

    @Test
    void parse_expiredToken_empty() {
        Clock anHourAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneOffset.UTC);
        String token = new JwtProvider(properties, anHourAgo).createAccessToken(7L, MemberRole.OWNER);

        assertThat(new JwtProvider(properties, Clock.systemUTC()).parse(token)).isEmpty();
    }

    @Test
    void parse_signedWithOtherKey_empty() {
        JwtProperties otherProperties = new JwtProperties(randomSecret(), Duration.ofMinutes(30), Duration.ofDays(14));
        String token = new JwtProvider(otherProperties, Clock.systemUTC()).createAccessToken(7L, MemberRole.ADMIN);

        assertThat(new JwtProvider(properties, Clock.systemUTC()).parse(token)).isEmpty();
    }

    @Test
    void parse_malformed_empty() {
        assertThat(new JwtProvider(properties, Clock.systemUTC()).parse("not-a-jwt")).isEmpty();
    }
}
