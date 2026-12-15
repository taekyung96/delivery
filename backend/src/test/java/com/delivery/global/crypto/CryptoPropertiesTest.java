package com.delivery.global.crypto;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 암호화·HMAC 키 설정 검증(형식, 서로 다른 값)과 비밀값 마스킹을 확인한다.
 */
class CryptoPropertiesTest {

    private static String randomBase64Key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void constructor_equalKeys_rejected() {
        String key = randomBase64Key();

        assertThatThrownBy(() -> new CryptoProperties(key, key))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void constructor_nonBase64Key_rejected() {
        assertThatThrownBy(() -> new CryptoProperties("not-base64!!", randomBase64Key()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void toString_masksKeys() {
        String encryptKey = randomBase64Key();
        String hmacKey = randomBase64Key();
        CryptoProperties properties = new CryptoProperties(encryptKey, hmacKey);

        String text = properties.toString();

        assertThat(text).doesNotContain(encryptKey).doesNotContain(hmacKey).contains("****");
    }
}
