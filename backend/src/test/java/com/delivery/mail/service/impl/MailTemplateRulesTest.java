package com.delivery.mail.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.mail.entity.MailTemplateVariable;
import com.delivery.mail.vo.MailVariableRequestVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class MailTemplateRulesTest {

    private static final String BUTTON = "<p><a data-mail-button href=\"{setupUrl}\">정하기</a></p>";

    private static void validate(String subject, String bodyHtml) {
        MailTemplateRules.validate(subject, MailHtmlComposer.compose(bodyHtml),
                MailTemplateRules.systemVariables("OWNER_PASSWORD_SETUP", OffsetDateTime.now()));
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

    private static MailVariableRequestVo variable(String key, String label, boolean required, String fallback) {
        return new MailVariableRequestVo(key, label, "예시", required, fallback);
    }

    @Test
    void definitions_ok() {
        assertThat(MailTemplateRules.definitions(List.of(variable("storeName", "가게 이름", true, null),
                variable("v2", "담당자", false, "고객센터")), Set.of(), 0))
                .extracting(MailTemplateVariable::variableKey, MailTemplateVariable::sortOrder)
                .containsExactly(tuple("storeName", 0), tuple("v2", 1));
    }

    @Test
    void definitions_rejectsBadKeyLabelDefaultAndReusedNumber() {
        for (List<MailVariableRequestVo> requested : List.of(
                List.of(variable("userName", "별명", true, null)),
                List.of(variable("v1", "이메일", true, null)),
                List.of(variable("v1", "이름", true, null)),
                List.of(variable("v1", "담당자", true, null), variable("v2", "담당자", true, null)),
                List.of(variable("v1", "담당자", false, " ")),
                List.of(variable("v1", "담당자", false, "두 줄\n입력")),
                List.of(variable("v3", "담당자", true, null)))) {
            assertThatThrownBy(() -> MailTemplateRules.definitions(requested, Set.of(), 3))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
