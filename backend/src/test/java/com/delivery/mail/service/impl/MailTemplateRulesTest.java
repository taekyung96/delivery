package com.delivery.mail.service.impl;

import com.delivery.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MailTemplateRulesTest {

    private static final String BUTTON = "<p><a data-mail-button href=\"{setupUrl}\">정하기</a></p>";

    private static void validate(String subject, String bodyHtml) {
        MailTemplateRules.validate(subject, MailHtmlComposer.compose(bodyHtml),
                MailTemplateRules.variablesOf("OWNER_PASSWORD_SETUP", OffsetDateTime.now()));
    }

    @Test
    void validate_ok() {
        assertThatCode(() -> validate("{userName}님 {expiresAt}", "<p>{userName}</p>" + BUTTON))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "' '            | <p>a</p>            | 1~200자",
            "제목 {setupUrl} | <p>a</p>            | 제목에 쓸 수 없는",
            "제목 {foo}      | <p>a</p>            | 제목에 쓸 수 없는",
            "제목            | <p>{foo}</p>        | 본문에 쓸 수 없는"})
    void validate_rejects(String subject, String extraBody, String message) {
        assertThatThrownBy(() -> validate(subject, extraBody + BUTTON))
                .isInstanceOf(BusinessException.class).hasMessageContaining(message);
    }

    @Test
    void validate_rejectsLongSubjectLineBreakEmptyBodyAndMissingButton() {
        assertThatThrownBy(() -> validate("가".repeat(201), BUTTON)).hasMessageContaining("1~200자");
        assertThatThrownBy(() -> validate("가\n나", BUTTON)).hasMessageContaining("줄바꿈");
        assertThatThrownBy(() -> validate("가", "<p> </p>")).hasMessageContaining("본문을 입력");
        assertThatThrownBy(() -> validate("가", "<p>{setupUrl}</p>")).hasMessageContaining("버튼");
        assertThatThrownBy(() -> validate("가", "<p><a data-mail-button href=\"https://a.com\">x</a></p>"))
                .hasMessageContaining("버튼");
        assertThatThrownBy(() -> validate("가", "<p>a<a data-mail-button href=\"{setupUrl}\"> </a></p>"))
                .hasMessageContaining("버튼");
    }
}
