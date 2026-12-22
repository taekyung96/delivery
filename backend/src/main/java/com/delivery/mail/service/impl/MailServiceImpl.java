package com.delivery.mail.service.impl;

import com.delivery.mail.AppMailProperties;
import com.delivery.mail.entity.MailSendHistoryEntity;
import com.delivery.mail.entity.MailTemplateEntity;
import com.delivery.mail.repository.MailSendHistoryRepository;
import com.delivery.mail.repository.MailTemplateRepository;
import com.delivery.mail.service.MailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 템플릿 기반 메일 발송 구현 (S6, D5). 토스 API 호출과 같은 이유로 느릴 수 있는 SMTP 호출은 트랜잭션 밖에서
 * 하고, 발송 이력 저장(단건 save)은 그 자체로 독립 트랜잭션이라 별도로 @Transactional을 걸지 않는다.
 */
@Slf4j
@Service
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;
    private final MailTemplateRepository mailTemplateRepository;
    private final MailSendHistoryRepository mailSendHistoryRepository;
    private final AppMailProperties appMailProperties;
    private final Clock clock;
    /** 메일 비활성화(D5) 판단 기준. 공백 여부만 확인하고 값 자체는 로그에 남기지 않는다. */
    private final String mailPassword;

    public MailServiceImpl(JavaMailSender mailSender, MailTemplateRepository mailTemplateRepository,
                            MailSendHistoryRepository mailSendHistoryRepository, AppMailProperties appMailProperties,
                            Clock clock, @Value("${spring.mail.password:}") String mailPassword) {
        this.mailSender = mailSender;
        this.mailTemplateRepository = mailTemplateRepository;
        this.mailSendHistoryRepository = mailSendHistoryRepository;
        this.appMailProperties = appMailProperties;
        this.clock = clock;
        this.mailPassword = mailPassword;
    }

    @Override
    public boolean send(String templateCode, Long userId, String recipientEmail, Map<String, String> placeholders) {
        MailTemplateEntity template = mailTemplateRepository.findById(templateCode)
                .filter(MailTemplateEntity::isUsable)
                .orElseThrow(() -> new IllegalStateException("메일 템플릿이 없거나 꺼져 있어요: " + templateCode));
        return deliver(templateCode, userId, recipientEmail,
                render(template.getSubject(), placeholders, false),
                render(template.getBodyHtml(), placeholders, true),
                render(template.getBodyText(), placeholders, false),
                false);
    }

    @Override
    public boolean sendTest(String templateCode, Long userId, String recipientEmail, String subject, String html,
                            String text) {
        return deliver(templateCode, userId, recipientEmail, subject, html, text, true);
    }

    private boolean deliver(String templateCode, Long userId, String recipientEmail, String subject, String html,
                            String text, boolean test) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (mailPassword == null || mailPassword.isBlank()) {
            // 로컬 등에서 메일 서버 설정 없이도 기동·확인할 수 있게 발송을 건너뛴다 (D5)
            saveHistory(templateCode, userId, recipientEmail, false,
                    MailSendHistoryEntity.FAILURE_REASON_MAIL_DISABLED, now, test);
            return false;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(appMailProperties.from(), appMailProperties.fromName());
            helper.setTo(recipientEmail);
            helper.setSubject(subject);
            helper.setText(text, html);
            mailSender.send(message);
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            // 본문·수신자·예외 메시지는 남기지 않는다 — 실패 원인은 예외 클래스명만 이력에 남긴다
            log.warn("메일 발송에 실패했어요: templateCode={}, reason={}", templateCode, e.getClass().getSimpleName());
            saveHistory(templateCode, userId, recipientEmail, false, e.getClass().getSimpleName(), now, test);
            return false;
        }
        saveHistory(templateCode, userId, recipientEmail, true, null, now, test);
        return true;
    }

    private void saveHistory(String templateCode, Long userId, String recipientEmail, boolean success,
                              String failureReason, OffsetDateTime at, boolean test) {
        MailSendHistoryEntity history = success
                ? MailSendHistoryEntity.success(templateCode, userId, recipientEmail, at, test)
                : MailSendHistoryEntity.failure(templateCode, userId, recipientEmail, failureReason, at, test);
        mailSendHistoryRepository.save(history);
    }

    /**
     * {키} 자리를 값으로 바꾼다. HTML 본문에 넣는 값은 이스케이프해 태그 주입을 막는다(예: 사용자 이름에
     * &lt;script&gt;가 들어 있어도 글자 그대로 보인다).
     */
    static String render(String template, Map<String, String> placeholders, boolean escapeHtml) {
        String result = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String value = escapeHtml ? HtmlUtils.htmlEscape(entry.getValue()) : entry.getValue();
            result = result.replace("{" + entry.getKey() + "}", value);
        }
        return result;
    }
}
