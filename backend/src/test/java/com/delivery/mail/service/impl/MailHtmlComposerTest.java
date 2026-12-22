package com.delivery.mail.service.impl;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MailHtmlComposerTest {

    private static final String BUTTON = "<p style=\"text-align: center\">"
            + "<a data-mail-button href=\"{setupUrl}\">정하기</a></p>";

    @Test
    void compose_removesDisallowedTagsAttributesAndLinks() {
        String html = MailHtmlComposer.compose("<p onclick=\"x()\" style=\"color:red\">안녕<script>alert(1)</script>"
                + "<img src=x onerror=a></p><p><a href=\"javascript:alert(1)\">누르기</a>"
                + "<a href=\" JaVaScRiPt:x\">둘</a><a href=\"data:text/html,x\">셋</a></p>").html();

        assertThat(html)
                .doesNotContain("script", "onclick", "onerror", "<img", "color:red", "data:text", "<a ")
                .contains("안녕", "누르기");
    }

    @Test
    void compose_isIdempotentAndKeepsOneWrapper() {
        MailHtmlComposer.Composed once = MailHtmlComposer.compose("<h2>제목</h2><p>{userName}님</p><p></p>"
                + "<ul><li><p>하나 &amp; 둘</p></li></ul>" + BUTTON
                + "<p data-size=\"small\"><a href=\"https://example.com/?a=1&amp;b=2\">안내</a><br>끝</p>");
        MailHtmlComposer.Composed twice = MailHtmlComposer.compose(once.html());

        assertThat(twice).isEqualTo(once);
        assertThat(once.html().split("max-width: 480px", -1)).hasSize(2);
        assertThat(once.buttonOk()).isTrue();
    }

    @Test
    void compose_buildsText() {
        String text = MailHtmlComposer.compose("<p>안녕</p>" + BUTTON
                + "<ul><li><p>하나</p></li><li><p>둘</p></li></ul>").text();

        assertThat(text).isEqualTo("안녕\n\n정하기\n{setupUrl}\n\n- 하나\n- 둘");
    }

    @Test
    void render_escapesNameInsideComposedHtml() {
        String composed = MailHtmlComposer.compose("<p><a href=\"https://example.com/{userName}\">{userName}</a></p>")
                .html();
        String html = MailServiceImpl.render(composed, Map.of("userName", "\"><script>'x"), true);

        assertThat(html).doesNotContain("<script>", "\"><script").contains("&quot;&gt;&lt;script&gt;&#39;x");
    }
}
