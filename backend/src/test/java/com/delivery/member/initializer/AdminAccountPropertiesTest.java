package com.delivery.member.initializer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 운영자 계정 설정값의 비밀값 마스킹을 확인한다.
 */
class AdminAccountPropertiesTest {

    @Test
    void toString_masksEmailAndPassword() {
        AdminAccountProperties properties = new AdminAccountProperties("admin@test.com", "adminpass123");

        String text = properties.toString();

        assertThat(text).doesNotContain("admin@test.com").doesNotContain("adminpass123").contains("****");
    }
}
