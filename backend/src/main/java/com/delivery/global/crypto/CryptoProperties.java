package com.delivery.global.crypto;

import com.delivery.global.util.CryptoUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

import javax.crypto.SecretKey;

/**
 * 암호화·HMAC 키 설정 (환경 변수 CRYPTO_ENCRYPT_KEY, CRYPTO_HMAC_KEY).
 * 키가 없거나 32바이트가 아니면 시작할 때 실패한다.
 */
@ConfigurationProperties(prefix = "crypto")
public record CryptoProperties(String encryptKey, String hmacKey) {

    public CryptoProperties {
        CryptoUtils.decodeKey(encryptKey, "CRYPTO_ENCRYPT_KEY");
        CryptoUtils.decodeKey(hmacKey, "CRYPTO_HMAC_KEY");
        if (encryptKey.equals(hmacKey)) {
            throw new IllegalStateException("CRYPTO_ENCRYPT_KEY와 CRYPTO_HMAC_KEY는 서로 달라야 해요");
        }
    }

    public SecretKey encryptSecretKey() {
        return CryptoUtils.aesKey(encryptKey);
    }

    public byte[] hmacKeyBytes() {
        return CryptoUtils.decodeKey(hmacKey, "CRYPTO_HMAC_KEY");
    }

    /** 로그·예외 메시지에 키 원문이 찍히지 않도록 마스킹한다. */
    @Override
    public String toString() {
        return "CryptoProperties[encryptKey=****, hmacKey=****]";
    }
}
