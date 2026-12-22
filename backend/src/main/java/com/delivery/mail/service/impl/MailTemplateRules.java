package com.delivery.mail.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.mail.vo.MailVariableResponseVo;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 템플릿 코드별 치환문자 목록과 저장 검사.
 */
final class MailTemplateRules {

    private static final int SUBJECT_MAX_LENGTH = 200;
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z]+)}");
    private static final DateTimeFormatter SAMPLE_EXPIRES_AT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private MailTemplateRules() {
    }

    /** 템플릿에서 쓸 수 있는 치환문자. 등록되지 않은 템플릿은 빈 목록. */
    static List<MailVariableResponseVo> variablesOf(String templateCode, OffsetDateTime now) {
        if (!"OWNER_PASSWORD_SETUP".equals(templateCode)) {
            return List.of();
        }
        return List.of(
                new MailVariableResponseVo("userName", "받는 사람 이름", "김민준", true, false),
                new MailVariableResponseVo("expiresAt", "링크 만료 시각",
                        SAMPLE_EXPIRES_AT.format(now.plusHours(1)), true, false),
                new MailVariableResponseVo("setupUrl", "비밀번호 설정 링크", "https://…/password/setup", false, true));
    }

    /**
     * 정화한 결과로 저장 조건을 확인한다. 어긋나면 어느 항목인지 알려 주는 INVALID_INPUT.
     */
    static void validate(String subject, MailHtmlComposer.Composed body, List<MailVariableResponseVo> variables) {
        if (subject.isBlank() || subject.length() > SUBJECT_MAX_LENGTH) {
            throw invalid("제목은 1~200자로 입력해 주세요");
        }
        if (LINE_BREAK.matcher(subject).find()) {
            throw invalid("제목에는 줄바꿈을 넣을 수 없어요");
        }
        if (body.text().isBlank()) {
            throw invalid("본문을 입력해 주세요");
        }
        boolean needsButton = variables.stream()
                .anyMatch(v -> v.required() && v.key().equals("setupUrl"));
        if (needsButton && !body.buttonOk()) {
            throw invalid("본문에 비밀번호 설정 버튼이 있어야 해요");
        }
        requireKnown("제목", subject, variables.stream()
                .filter(MailVariableResponseVo::subjectAllowed)
                .map(MailVariableResponseVo::key)
                .collect(Collectors.toSet()));
        Set<String> all = variables.stream().map(MailVariableResponseVo::key).collect(Collectors.toSet());
        requireKnown("본문", body.html(), all);
        requireKnown("본문", body.text(), all);
    }

    private static void requireKnown(String where, String value, Set<String> allowed) {
        Matcher matcher = PLACEHOLDER.matcher(value);
        while (matcher.find()) {
            if (!allowed.contains(matcher.group(1))) {
                throw invalid(where + "에 쓸 수 없는 치환문자예요: " + matcher.group());
            }
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }
}
