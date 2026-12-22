package com.delivery.mail.service;

import java.util.Map;

/**
 * 템플릿 기반 메일 발송.
 */
public interface MailService {

    /**
     * 템플릿 코드로 메일을 보낸다. DB에서 템플릿을 읽어 치환 변수를 채우고, HTML + 텍스트 멀티파트로 보낸다.
     * SMTP 발송에 실패해도 예외를 던지지 않고 결과로만 알려준다 — 발송 이력은 성공·실패 모두 남긴다.
     * 메일 설정(spring.mail.password)이 비어 있으면 발송을 건너뛰고 MAIL_DISABLED로 기록한다 (D5).
     *
     * @param templateCode   tb_mail_template.template_code — 없거나 use_yn=N이면 예외를 던진다(설정 오류)
     * @param userId         수신 회원 ID — 발송 이력에 남긴다
     * @param recipientEmail 수신 이메일(평문)
     * @param placeholders   {userName} 등 치환 값 — HTML 본문에 들어갈 값은 이스케이프해서 넣는다
     * @return 발송 성공 여부
     */
    boolean send(String templateCode, Long userId, String recipientEmail, Map<String, String> placeholders);

    /**
     * 저장하지 않은 내용(치환 완료)을 테스트로 보낸다. 실패·메일 미설정 처리는 {@link #send}와 같고, 이력에 test_yn=Y로 남긴다.
     *
     * @return 발송 성공 여부
     */
    boolean sendTest(String templateCode, Long userId, String recipientEmail, String subject, String html, String text);

    /**
     * 완성된 메일 1통을 메일 서버에 넘긴다. 이력은 남기지 않는다.
     *
     * @return 성공이면 null, 실패면 MAIL_DISABLED 또는 예외 클래스명
     */
    String transmit(String recipientEmail, String subject, String html, String text);
}
