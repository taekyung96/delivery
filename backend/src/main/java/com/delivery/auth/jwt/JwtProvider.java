package com.delivery.auth.jwt;

import com.delivery.user.entity.UserRole;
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
    /** 비밀번호 변경이 필요한 상태로 발급됐는지 표시하는 클레임 (D3). */
    private static final String PASSWORD_CHANGE_REQUIRED_CLAIM = "pwd_change";

    private final SecretKey key;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtProvider(JwtProperties jwtProperties, Clock clock) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtProperties.secret()));
        this.accessTokenTtl = jwtProperties.accessTokenTtl();
        this.clock = clock;
    }

    /**
     * subject = 회원 ID, role 클레임 = 역할, pwd_change 클레임 = 비밀번호 변경 필요 여부 (D3).
     *
     * @param passwordChangeRequired 로그인 직후 비밀번호 변경이 필요한 상태(INITIAL·EXPIRED)인지
     */
    public String createAccessToken(Long userId, UserRole userRole, boolean passwordChangeRequired) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(ROLE_CLAIM, userRole.name())
                .claim(PASSWORD_CHANGE_REQUIRED_CLAIM, passwordChangeRequired)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(key)
                .compact();
    }

    /** 서명·만료를 검증하고 회원 정보를 꺼낸다. 유효하지 않으면 빈 값. */
    public Optional<AuthUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String subject = claims.getSubject();
            String role = claims.get(ROLE_CLAIM, String.class);
            // role 클레임이 없으면 UserRole.valueOf(null)이 NPE를 던지므로 먼저 걸러낸다
            if (subject == null || role == null) {
                return Optional.empty();
            }
            boolean passwordChangeRequired = Boolean.TRUE.equals(claims.get(PASSWORD_CHANGE_REQUIRED_CLAIM, Boolean.class));
            // jjwt는 iat을 초 단위(NumericDate)로 다뤄 Date에도 초 정밀도만 남는다 — Access 토큰 즉시 무효화(A2) 비교가 이를 전제한다
            Instant issuedAt = claims.getIssuedAt() != null ? claims.getIssuedAt().toInstant() : clock.instant();
            return Optional.of(new AuthUser(Long.valueOf(subject), UserRole.valueOf(role), passwordChangeRequired,
                    issuedAt));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
