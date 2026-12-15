package com.delivery.global.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 이메일 정규화(앞뒤 공백 제거 + 소문자)를 확인한다.
 */
class EmailUtilsTest {

    @Test
    void normalize_trimsAndLowercases() {
        assertThat(EmailUtils.normalize("  Owner@Test.COM ")).isEqualTo("owner@test.com");
    }
}
