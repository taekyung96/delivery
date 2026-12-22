package com.delivery.mail.service.impl;

import com.delivery.mail.AppMailProperties;
import com.delivery.mail.vo.MailPreviewResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 정화한 내용에 값을 넣어 미리보기 응답을 만든다. */
@Component
@RequiredArgsConstructor
class MailPreviewFactory {

    private static final int SUMMARY_MAX_LENGTH = 90;

    private final AppMailProperties appMailProperties;

    MailPreviewResponseVo create(String subject, String html, String text, Map<String, String> values) {
        String summary = MailServiceImpl.render(text, values, false).replaceAll("\\s+", " ");
        return new MailPreviewResponseVo(appMailProperties.fromName(),
                MailServiceImpl.render(subject, values, false),
                MailServiceImpl.render(html, values, true),
                summary.substring(0, Math.min(summary.length(), SUMMARY_MAX_LENGTH)));
    }
}
