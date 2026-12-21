package com.delivery.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 메일 발송 설정. {@code spring.mail.*}(SMTP 서버)과는 별개로, 보내는 사람 표시값과
 * D5(메일 미발송 시 로컬 전용 설정 링크 노출) 플래그를 담는다.
 *
 * @param from                       보내는 사람 이메일
 * @param fromName                   보내는 사람 표시 이름
 * @param exposeSetupUrlWhenUnsent   메일을 못 보냈을 때 응답에 설정 링크를 담을지 — application-local.yml에서만 true (D5)
 */
@ConfigurationProperties(prefix = "app.mail")
public record AppMailProperties(String from, String fromName,
                                 @DefaultValue("false") boolean exposeSetupUrlWhenUnsent) {
}
