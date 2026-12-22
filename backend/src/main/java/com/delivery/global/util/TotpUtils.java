package com.delivery.global.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.OptionalLong;

/**
 * 인증 앱 코드(TOTP, RFC 6238: SHA-1·30초·6자리)와 Base32(RFC 4648) 유틸 (ADR 0033).
 */
public final class TotpUtils {

    private static final int STEP_SECONDS = 30;
    private static final int ALLOWED_STEPS = 1;
    private static final int SECRET_BYTES = 20;
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private TotpUtils() {
    }

    /** 새 비밀키(160비트)를 Base32로 만든다. */
    public static String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return base32Encode(bytes);
    }

    /** 시각이 속한 30초 칸 번호. */
    public static long step(Instant at) {
        return at.getEpochSecond() / STEP_SECONDS;
    }

    /** 30초 칸의 6자리 코드. */
    public static String code(byte[] key, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ByteBuffer.wrap(hash, offset, Integer.BYTES).getInt() & 0x7fffffff;
            return String.format("%06d", binary % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("코드 계산에 실패했어요", e);
        }
    }

    /**
     * 앞뒤 한 칸 안에서 코드가 맞는 칸을 찾는다.
     *
     * @param lastUsedStep 이미 쓴 칸 — 이 칸과 그 이전은 거부한다. 없으면 null
     */
    public static OptionalLong matchStep(String base32Secret, String code, Instant now, Long lastUsedStep) {
        byte[] key = base32Decode(base32Secret);
        byte[] given = code.getBytes(StandardCharsets.UTF_8);
        long current = step(now);
        OptionalLong matched = OptionalLong.empty();
        // 걸리는 시간이 맞은 칸에 따라 달라지지 않도록 세 칸을 모두 비교한다
        for (long step = current - ALLOWED_STEPS; step <= current + ALLOWED_STEPS; step++) {
            boolean equal = MessageDigest.isEqual(code(key, step).getBytes(StandardCharsets.UTF_8), given);
            if (equal && (lastUsedStep == null || step > lastUsedStep)) {
                matched = OptionalLong.of(step);
            }
        }
        return matched;
    }

    public static String base32Encode(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : bytes) {
            buffer = (buffer << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                bits -= 5;
                out.append(BASE32.charAt((buffer >> bits) & 31));
            }
        }
        if (bits > 0) {
            out.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return out.toString();
    }

    public static byte[] base32Decode(String text) {
        byte[] out = new byte[text.length() * 5 / 8];
        int buffer = 0;
        int bits = 0;
        int index = 0;
        for (char c : text.toCharArray()) {
            int value = BASE32.indexOf(c);
            if (value < 0) {
                throw new IllegalArgumentException("Base32 형식이 아니에요");
            }
            buffer = (buffer << 5) | value;
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                out[index++] = (byte) (buffer >> bits);
            }
        }
        return out;
    }
}
