package com.delivery.mail.service.impl;

import com.delivery.auth.service.PasswordSetupMailer;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.mail.entity.MailTemplateEntity;
import com.delivery.mail.entity.MailTemplateVariable;
import com.delivery.mail.entity.TemplateType;
import com.delivery.mail.vo.MailVariableRequestVo;
import com.delivery.mail.vo.MailVariableResponseVo;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 템플릿 코드별 치환문자 목록과 저장 검사.
 */
final class MailTemplateRules {

    private static final int SUBJECT_MAX_LENGTH = 200;
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");
    private static final int VALUE_MAX_LENGTH = 100;
    /** 다른 글자에 바로 붙은 설정 링크. */
    private static final Pattern ATTACHED_SETUP_URL = Pattern.compile("\\S\\{setupUrl}");
    private static final Pattern KEY = Pattern.compile("storeName|v[1-9][0-9]?");
    private static final MailVariableResponseVo NAME =
            new MailVariableResponseVo("userName", "이름", "김민준", true, true, null);
    private static final DateTimeFormatter SAMPLE_EXPIRES_AT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private MailTemplateRules() {
    }

    /** 템플릿에서 쓸 수 있는 치환문자. 캠페인용은 기본 제공(이름)과 운영자가 더한 것. */
    static List<MailVariableResponseVo> variablesOf(MailTemplateEntity template, OffsetDateTime now) {
        if (template.getTemplateType() == TemplateType.CAMPAIGN) {
            return campaignVariables(template.getVariables().stream()
                    .map(v -> new MailVariableRequestVo(v.variableKey(), v.variableLabel(), v.sampleValue(),
                            v.required(), v.defaultValue()))
                    .toList());
        }
        return systemVariables(template.getTemplateCode(), now);
    }

    static List<MailVariableResponseVo> systemVariables(String templateCode, OffsetDateTime now) {
        if (!PasswordSetupMailer.isSetupTemplate(templateCode)) {
            return List.of(NAME);
        }
        return List.of(
                NAME,
                new MailVariableResponseVo("expiresAt", "링크 만료 시각",
                        SAMPLE_EXPIRES_AT.format(now.plusHours(1)), true, false, null),
                new MailVariableResponseVo("setupUrl", "설정 링크", "https://…/password/setup", false, true, null));
    }

    static List<MailVariableResponseVo> campaignVariables(List<MailVariableRequestVo> added) {
        return Stream.concat(Stream.of(NAME), added.stream()
                        .map(v -> new MailVariableResponseVo(v.key(), v.label(), v.sample(), true, v.required(),
                                v.defaultValue())))
                .toList();
    }

    /**
     * 운영자가 정한 치환문자의 key 형식·중복·라벨 규칙을 확인하고 다듬어 돌려준다.
     *
     * @param existingKeys 이미 저장된 key. 새 key의 번호는 lastNo보다 커야 한다(지운 번호 재사용 금지)
     */
    static List<MailTemplateVariable> definitions(List<MailVariableRequestVo> requested, Set<String> existingKeys,
                                                   int lastNo) {
        Set<String> keys = new HashSet<>();
        Set<String> labels = new HashSet<>(List.of("이메일", NAME.label(), "이유"));
        List<MailTemplateVariable> result = new ArrayList<>();
        for (MailVariableRequestVo v : requested) {
            String key = v.key();
            String label = v.label().strip();
            if (!KEY.matcher(key).matches() || !keys.add(key)
                    || (!existingKeys.contains(key) && numberOf(key) != 0 && numberOf(key) <= lastNo)) {
                throw invalid("치환문자를 다시 추가해 주세요");
            }
            if (label.isEmpty() || !labels.add(label)) {
                throw invalid("치환문자 이름은 비우거나 겹칠 수 없어요(\"이메일\"·\"이름\"·\"이유\" 제외): " + label);
            }
            String fallback = v.defaultValue() == null ? "" : v.defaultValue().strip();
            if (!v.required() && fallback.isEmpty()) {
                throw invalid("필수가 아닌 치환문자는 기본값이 있어야 해요: " + label);
            }
            String sample = v.sample() == null || v.sample().isBlank() ? (fallback.isEmpty() ? label : fallback)
                    : v.sample().strip();
            requireSingleLine(label, sample);
            requireSingleLine(label, fallback);
            result.add(new MailTemplateVariable(key, label, sample, v.required(),
                    v.required() ? null : fallback, result.size()));
        }
        return result;
    }

    /** v3 → 3. 번호가 없는 key(storeName)는 0. */
    static int numberOf(String key) {
        return key.startsWith("v") ? Integer.parseInt(key.substring(1)) : 0;
    }

    /** 치환 값은 한 줄 100자까지 (제목 헤더 주입 방지). */
    static boolean isValidValue(String value) {
        return value.length() <= VALUE_MAX_LENGTH && !LINE_BREAK.matcher(value).find();
    }

    static void requireSingleLine(String label, String value) {
        if (!isValidValue(value)) {
            throw invalid(label + "은(는) 한 줄로 100자까지 넣을 수 있어요");
        }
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
        boolean needsButton = variables.stream().anyMatch(v -> v.key().equals("setupUrl"));
        if (needsButton && !body.buttonOk()) {
            throw invalid("본문에 비밀번호 설정 버튼이 있어야 해요");
        }
        // 텍스트 본문에는 링크 주소도 들어 있다. 다른 주소의 일부가 되면 누를 때 설정 토큰이 그 사이트로 넘어간다
        if (ATTACHED_SETUP_URL.matcher(body.text()).find()) {
            throw invalid("설정 링크는 다른 글자에 붙여 쓸 수 없어요. 앞을 띄워 주세요");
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
        Matcher matcher = MailServiceImpl.PLACEHOLDER.matcher(value);
        while (matcher.find()) {
            if (!allowed.contains(matcher.group(1))) {
                throw invalid(where + "에 쓸 수 없는 치환문자예요: " + matcher.group());
            }
        }
    }

    static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }
}
