package com.delivery.global.crypto;

import com.delivery.global.util.CryptoUtils;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

/**
 * 개인정보 컬럼(~_enc)을 저장할 때 암호화하고 읽을 때 복호화하는 JPA 컨버터 (ADR 0010).
 * 사용: {@code @Convert(converter = EncryptConverter.class)}
 */
@Component
@Converter
public class EncryptConverter implements AttributeConverter<String, String> {

    private final SecretKey key;

    public EncryptConverter(CryptoProperties cryptoProperties) {
        this.key = cryptoProperties.encryptSecretKey();
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return attribute == null ? null : CryptoUtils.encrypt(attribute, key);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return dbData == null ? null : CryptoUtils.decrypt(dbData, key);
    }
}
