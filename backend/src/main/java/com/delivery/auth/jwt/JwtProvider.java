package com.delivery.auth.jwt;

import com.delivery.member.entity.MemberRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Access 토큰(JWT, HS256) 발급·검증. 토큰 원문은 로그에 남기지 않는다.
 */
@Component
public class JwtProvider {

    private static final String ROLE_CLAIM = "role";

    private final SecretKey key;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtProvider(JwtProperties jwtProperties, Clock clock) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtProperties.secret()));
        this.accessTokenTtl = jwtProperties.accessTokenTtl();
        this.clock = clock;
    }

    /** subject = 회원 ID, role 클레임 = 역할. */
    public String createAccessToken(Long memberId, MemberRole role) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(key)
                .compact();
    }

    /** 서명·만료를 검증하고 회원 정보를 꺼낸다. 유효하지 않으면 빈 값. */
    public Optional<AuthMember> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String subject = claims.getSubject();
            String role = claims.get(ROLE_CLAIM, String.class);
            // role 클레임이 없으면 MemberRole.valueOf(null)이 NPE를 던지므로 먼저 걸러낸다
            if (subject == null || role == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthMember(Long.valueOf(subject), MemberRole.valueOf(role)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
