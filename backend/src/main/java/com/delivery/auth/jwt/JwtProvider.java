package com.delivery.auth.jwt;

import com.delivery.global.util.CryptoUtils;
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
import java.util.HexFormat;
import java.util.Optional;

/**
 * Access 토큰(JWT, HS256) 발급·검증. 토큰 원문은 로그에 남기지 않는다.
 */
@Component
public class JwtProvider {

    private static final String ROLE_CLAIM = "role";
    /** 비밀번호 변경이 필요한 상태로 발급됐는지 표시하는 클레임 (D3). */
    private static final String PASSWORD_CHANGE_REQUIRED_CLAIM = "pwd_change";

    private static final String PURPOSE_CLAIM = "purpose";
    private static final String OTP_PENDING_PURPOSE = "otp_pending";
    private static final String RECOVERY_CLAIM = "recovery";
    private static final String STAMP_CLAIM = "stamp";
    /** 2차 인증 대기 토큰 유효 시간. */
    public static final Duration OTP_PENDING_TTL = Duration.ofMinutes(10);

    private final SecretKey key;
    /** 2차 인증 대기 토큰 전용 키. 서명 키에서 용도를 구분해 만들어, 두 토큰은 서로의 검증을 통과하지 못한다. */
    private final SecretKey otpPendingKey;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtProvider(JwtProperties jwtProperties, Clock clock) {
        byte[] secret = Decoders.BASE64.decode(jwtProperties.secret());
        this.key = Keys.hmacShaKeyFor(secret);
        this.otpPendingKey = Keys.hmacShaKeyFor(HexFormat.of().parseHex(CryptoUtils.hmac(OTP_PENDING_PURPOSE, secret)));
        this.accessTokenTtl = jwtProperties.accessTokenTtl();
        this.clock = clock;
    }

    /**
     * subject = 회원 ID, role 클레임 = 역할, pwd_change 클레임 = 비밀번호 변경 필요 여부 (D3).
     *
     * @param passwordChangeRequired 로그인 직후 비밀번호 변경이 필요한 상태(INITIAL·EXPIRED)인지
     */
    public String createAccessToken(Long userId, UserRole userRole, boolean passwordChangeRequired) {
        return createAccessToken(userId, userRole, passwordChangeRequired, accessTokenTtl);
    }

    /** 만료까지의 시간을 정해서 만든다 (운영자 자동 로그아웃). */
    public String createAccessToken(Long userId, UserRole userRole, boolean passwordChangeRequired, Duration ttl) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(ROLE_CLAIM, userRole.name())
                .claim(PASSWORD_CHANGE_REQUIRED_CLAIM, passwordChangeRequired)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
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

    /** 2차 인증 대기 토큰을 만든다. */
    public String createOtpPendingToken(OtpPending pending) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(pending.userId()))
                .claim(PURPOSE_CLAIM, OTP_PENDING_PURPOSE)
                .claim(RECOVERY_CLAIM, pending.recovery())
                .claim(STAMP_CLAIM, pending.stamp())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(OTP_PENDING_TTL)))
                .signWith(otpPendingKey)
                .compact();
    }

    /** 2차 인증 대기 토큰을 검증한다. 없거나 만료됐거나 다른 용도의 토큰이면 빈 값. */
    public Optional<OtpPending> parseOtpPendingToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(otpPendingKey)
                    .require(PURPOSE_CLAIM, OTP_PENDING_PURPOSE)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(new OtpPending(Long.valueOf(claims.getSubject()),
                    Boolean.TRUE.equals(claims.get(RECOVERY_CLAIM, Boolean.class)),
                    claims.get(STAMP_CLAIM, String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
