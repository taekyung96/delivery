package com.delivery.global.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 이메일·IP 가림 규칙을 확인한다 (D3·D4).
 */
class MaskingUtilsTest {

    @Test
    void maskEmail_typical_showsFirstCharAndDomain() {
        assertThat(MaskingUtils.maskEmail("minjun.kim@naver.com")).isEqualTo("m****@naver.com");
    }

    @Test
    void maskEmail_shortLocalPart_stillShowsOneChar() {
        assertThat(MaskingUtils.maskEmail("a@test.com")).isEqualTo("a****@test.com");
    }

    @Test
    void maskEmail_null_returnsNull() {
        assertThat(MaskingUtils.maskEmail(null)).isNull();
    }

    @Test
    void maskEmail_notAnEmail_returnsAsIs() {
        assertThat(MaskingUtils.maskEmail("김민준")).isEqualTo("김민준");
    }

    @Test
    void maskIp_ipv4_showsFirstTwoOctets() {
        assertThat(MaskingUtils.maskIp("211.36.12.5")).isEqualTo("211.36.**.**");
    }

    @Test
    void maskIp_ipv6_showsFirstFourGroups() {
        assertThat(MaskingUtils.maskIp("2001:0db8:85a3:0000:0000:8a2e:0370:7334"))
                .isEqualTo("2001:0db8:85a3:0000::");
    }

    @Test
    void maskIp_null_returnsNull() {
        assertThat(MaskingUtils.maskIp(null)).isNull();
    }
}
