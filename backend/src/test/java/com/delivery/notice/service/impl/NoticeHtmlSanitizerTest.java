package com.delivery.notice.service.impl;

import com.delivery.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoticeHtmlSanitizerTest {

    @Test
    void removesScriptsHandlersAndUnknownTags() {
        String clean = NoticeHtmlSanitizer.sanitize("<script>alert(1)</script><p onclick=\"x()\">안녕"
                + "<img src=x onerror=alert(1)><iframe src=\"https://a.test\"></iframe></p><div><h1>큰 제목</h1></div>");

        assertThat(clean).isEqualTo("<p>안녕</p>큰 제목");
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "JAVASCRIPT:alert(1)", " data:text/html,x", "/relative",
            "{setupUrl}", "vbscript:x", ""})
    void unwrapsNonWebLinks(String href) {
        assertThat(NoticeHtmlSanitizer.sanitize("<p><a href=\"" + href + "\">링크</a></p>"))
                .isEqualTo("<p>링크</p>");
    }

    @Test
    void webLinkOpensInNewWindowAndDropsOtherAttributes() {
        String clean = NoticeHtmlSanitizer.sanitize(
                "<p><a href=\" https://a.test/x \" style=\"color:red\" target=\"_self\" data-mail-button>보기</a></p>");

        assertThat(clean).isEqualTo(
                "<p><a href=\"https://a.test/x\" target=\"_blank\" rel=\"noopener noreferrer\">보기</a></p>");
    }

    @Test
    void keepsOnlyTextAlignAndIsStableWhenRepeated() {
        String clean = NoticeHtmlSanitizer.sanitize("<p style=\"color:red; TEXT-ALIGN: CENTER\" data-size=\"small\">가</p>"
                + "<h2 style=\"position:fixed\">나</h2><ul style=\"x:y\"><li><strong>다</strong><br><em>라</em><u>마</u></li></ul>");

        assertThat(clean).isEqualTo("<p style=\"text-align: center;\">가</p><h2>나</h2>"
                + "<ul><li><strong>다</strong><br><em>라</em><u>마</u></li></ul>");
        assertThat(NoticeHtmlSanitizer.sanitize(clean)).isEqualTo(clean);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<p></p>", "<p><br></p><p>&nbsp; </p>", "<script>alert(1)</script>", "<img src=x>"})
    void rejectsBodyWithoutText(String html) {
        assertThatThrownBy(() -> NoticeHtmlSanitizer.sanitize(html)).isInstanceOf(BusinessException.class);
    }
}
