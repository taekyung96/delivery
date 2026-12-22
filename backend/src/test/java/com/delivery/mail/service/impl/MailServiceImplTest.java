package com.delivery.mail.service.impl;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 메일 템플릿 치환(placeholder) 로직. HTML 본문에 들어가는 값은 이스케이프해 태그 주입을 막는지 확인한다.
 */
class MailServiceImplTest {

    @Test
    void render_replacesAllPlaceholders() {
        String rendered = MailServiceImpl.render("{userName}님, {setupUrl} ({expiresAt})",
                Map.of("userName", "사장님", "setupUrl", "http://localhost:3000/x", "expiresAt", "2026-12-17 10:00"),
                false);

        assertThat(rendered).isEqualTo("사장님님, http://localhost:3000/x (2026-12-17 10:00)");
    }

    @Test
    void render_html_escapesInjectedTag() {
        String rendered = MailServiceImpl.render("안녕 {userName}", Map.of("userName", "<script>alert(1)</script>"),
                true);

        assertThat(rendered)
                .contains("&lt;script&gt;")
                .doesNotContain("<script>");
    }

    @Test
    void render_text_doesNotEscape() {
        String rendered = MailServiceImpl.render("안녕 {userName}", Map.of("userName", "<사장님>"), false);

        assertThat(rendered).isEqualTo("안녕 <사장님>");
    }

    /** 값 안의 {키}는 다시 바꾸지 않고, 모르는 키는 그대로 둔다. */
    @Test
    void render_singlePass() {
        assertThat(MailServiceImpl.render("{userName} {v1} {none}", Map.of("userName", "{v1}", "v1", "$1"), false))
                .isEqualTo("{v1} $1 {none}");
    }
}
