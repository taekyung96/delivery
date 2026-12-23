package com.delivery.payment.toss;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 토스페이먼츠 연결 설정 (환경 변수 TOSS_SECRET_KEY). 키가 비어 있으면 서버는 켜지고 결제 승인만 실패한다.
 */
@ConfigurationProperties(prefix = "toss")
public record TossProperties(String secretKey, String baseUrl) {

    /** 로그·예외 메시지에 키 원문이 찍히지 않도록 마스킹한다. */
    @Override
    public String toString() {
        return "TossProperties[secretKey=****, baseUrl=" + baseUrl + "]";
    }
}
