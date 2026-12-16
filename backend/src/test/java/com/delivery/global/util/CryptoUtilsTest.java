package com.delivery.global.util;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * AES-256-GCM 암호화·복호화, HMAC·SHA-256 해시, 키 검증을 확인한다.
 */
class CryptoUtilsTest {

    private static String randomBase64Key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final SecretKey key = CryptoUtils.aesKey(randomBase64Key());

    @Test
    void encrypt_thenDecrypt_returnsOriginal() {
        String encrypted = CryptoUtils.encrypt("owner@test.com", key);

        assertThat(encrypted).startsWith("v1:").doesNotContain("owner");
        assertThat(CryptoUtils.decrypt(encrypted, key)).isEqualTo("owner@test.com");
    }

    @Test
    void encrypt_samePlainText_differentCipherText() {
        assertThat(CryptoUtils.encrypt("same", key)).isNotEqualTo(CryptoUtils.encrypt("same", key));
    }

    @Test
    void decrypt_withOtherKey_fails() {
        String encrypted = CryptoUtils.encrypt("secret", key);
        SecretKey otherKey = CryptoUtils.aesKey(randomBase64Key());

        assertThatThrownBy(() -> CryptoUtils.decrypt(encrypted, otherKey))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decrypt_unknownVersion_rejected() {
        assertThatThrownBy(() -> CryptoUtils.decrypt("v9:abcd", key))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hmac_sameInput_sameHex64() {
        byte[] hmacKey = CryptoUtils.decodeKey(randomBase64Key(), "암호화 키");

        String first = CryptoUtils.hmac("owner@test.com", hmacKey);

        assertThat(first).hasSize(64).matches("[0-9a-f]+");
        assertThat(CryptoUtils.hmac("owner@test.com", hmacKey)).isEqualTo(first);
        assertThat(CryptoUtils.hmac("other@test.com", hmacKey)).isNotEqualTo(first);
    }

    @Test
    void sha256Hex_returnsHex64() {
        assertThat(CryptoUtils.sha256Hex("token")).hasSize(64).matches("[0-9a-f]+");
    }

    @Test
    void decodeKey_wrongLengthOrBlank_rejected() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> CryptoUtils.decodeKey(shortKey, "암호화 키")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> CryptoUtils.decodeKey("", "암호화 키")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> CryptoUtils.decodeKey(null, "암호화 키")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decodeKey_nonBase64_rejected() {
        assertThatThrownBy(() -> CryptoUtils.decodeKey("not-base64!!", "암호화 키"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decodeKey_withKeyName_messageNamesTheKey() {
        assertThatThrownBy(() -> CryptoUtils.decodeKey(null, "CRYPTO_ENCRYPT_KEY"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CRYPTO_ENCRYPT_KEY");
        assertThatThrownBy(() -> CryptoUtils.decodeKey(Base64.getEncoder().encodeToString(new byte[16]), "CRYPTO_HMAC_KEY"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CRYPTO_HMAC_KEY");
    }

    @Test
    void decrypt_malformedBase64Payload_rejected() {
        assertThatThrownBy(() -> CryptoUtils.decrypt("v1:not-base64!!", key))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decrypt_truncatedPayload_rejected() {
        // IV(12바이트)보다 짧은 페이로드 — 변조되거나 깨진 암호문을 흉내낸다
        String tooShort = "v1:" + Base64.getEncoder().encodeToString(new byte[5]);

        assertThatThrownBy(() -> CryptoUtils.decrypt(tooShort, key))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decrypt_tamperedCipherText_rejected() {
        String encrypted = CryptoUtils.encrypt("tamper-test", key);
        byte[] payload = Base64.getDecoder().decode(encrypted.substring("v1:".length()));
        payload[payload.length - 1] ^= 0x01;
        String tampered = "v1:" + Base64.getEncoder().encodeToString(payload);

        assertThatThrownBy(() -> CryptoUtils.decrypt(tampered, key))
                .isInstanceOf(IllegalStateException.class);
    }
}
