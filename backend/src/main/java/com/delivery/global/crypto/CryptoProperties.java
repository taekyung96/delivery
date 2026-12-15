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
        CryptoUtils.decodeKey(encryptKey);
        CryptoUtils.decodeKey(hmacKey);
    }

    public SecretKey encryptSecretKey() {
        return CryptoUtils.aesKey(encryptKey);
    }

    public byte[] hmacKeyBytes() {
        return CryptoUtils.decodeKey(hmacKey);
    }
}
