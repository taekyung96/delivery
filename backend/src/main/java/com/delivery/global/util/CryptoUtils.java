package com.delivery.global.util;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 개인정보 암호화(AES-256-GCM)와 해시(HMAC-SHA256, SHA-256) 유틸 (ADR 0010).
 * 키는 호출하는 쪽이 넘긴다. 키 설정은 {@code CryptoProperties}가 읽는다.
 */
public final class CryptoUtils {

    /** 암호문 앞에 붙는 키 버전. 키를 교체하면 v2로 구분한다. */
    private static final String VERSION_PREFIX = "v1:";
    private static final String CIPHER_ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BIT = 128;
    private static final int KEY_LENGTH = 32;
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private CryptoUtils() {
    }

    /**
     * base64 키 문자열을 32바이트로 풀고 길이를 검증한다. 오류 메시지에 쓸 일반 이름은 "암호화 키".
     *
     * @throws IllegalStateException 키가 없거나 base64 형식이 아니거나 32바이트가 아닐 때
     */
    public static byte[] decodeKey(String base64Key) {
        return decodeKey(base64Key, "암호화 키");
    }

    /**
     * base64 키 문자열을 32바이트로 풀고 길이를 검증한다. 오류 메시지에 {@code keyName}(환경 변수 이름 등)을 넣어
     * 어떤 키가 문제인지 바로 알 수 있게 한다.
     *
     * @throws IllegalStateException 키가 없거나 base64 형식이 아니거나 32바이트가 아닐 때
     */
    public static byte[] decodeKey(String base64Key, String keyName) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException(keyName + "가 설정되지 않았어요");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64Key);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(keyName + "는 base64로 인코딩한 32바이트여야 해요", e);
        }
        if (bytes.length != KEY_LENGTH) {
            throw new IllegalStateException(keyName + "는 base64로 인코딩한 32바이트여야 해요");
        }
        return bytes;
    }

    /** base64 키 문자열로 AES 키를 만든다. */
    public static SecretKey aesKey(String base64Key) {
        return new SecretKeySpec(decodeKey(base64Key), "AES");
    }

    /**
     * 암호화한다. 매번 무작위 IV를 써서 같은 값도 다른 암호문이 된다.
     *
     * @return {@code v1:} + base64(IV + 암호문)
     */
    public static String encrypt(String plainText, SecretKey key) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("암호화에 실패했어요", e);
        }
    }

    /**
     * 복호화한다.
     *
     * @throws IllegalArgumentException 지원하지 않는 버전일 때
     * @throws IllegalStateException    키가 다르거나 암호문이 변조·손상됐을 때(형식 오류, 길이 부족 포함)
     */
    public static String decrypt(String cipherText, SecretKey key) {
        if (!cipherText.startsWith(VERSION_PREFIX)) {
            throw new IllegalArgumentException("지원하지 않는 암호문 형식이에요");
        }
        try {
            byte[] payload = Base64.getDecoder().decode(cipherText.substring(VERSION_PREFIX.length()));
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BIT, payload, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(payload, IV_LENGTH, payload.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException | IndexOutOfBoundsException e) {
            // Base64 형식 오류, IV보다 짧은 페이로드, 변조로 인한 인증 태그 불일치를 모두 같은 오류로 묶는다
            throw new IllegalStateException("복호화에 실패했어요", e);
        }
    }

    /** 검색용 HMAC-SHA256 해시(16진수 64자). 암호화 키와 다른 키를 쓴다. */
    public static String hmac(String value, byte[] key) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("해시 생성에 실패했어요", e);
        }
    }

    /** SHA-256 해시(16진수 64자). Refresh 토큰처럼 충분히 무작위인 값을 저장할 때 쓴다. */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("해시 생성에 실패했어요", e);
        }
    }
}
