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

    @Test
    void maskAddress_keepsRoadNameOnly() {
        assertThat(MaskingUtils.maskAddress("테헤란로 123 · 4층 401호")).isEqualTo("테헤란로 ****");
        assertThat(MaskingUtils.maskAddress("서울 강남구 테헤란로 123")).isEqualTo("서울 강남구 테헤란로 ****");
    }

    @Test
    void maskAddress_digitInRoadName_dropsRoadName() {
        assertThat(MaskingUtils.maskAddress("서울 강남구 테헤란로4길 12")).isEqualTo("서울 강남구 ****");
        assertThat(MaskingUtils.maskAddress("123-4")).isEqualTo("****");
    }

    @Test
    void maskAddress_noDigit_keepsFirstTokenAndNeverDetail() {
        assertThat(MaskingUtils.maskAddress("행복마을 느티나무집 · 101동")).isEqualTo("행복마을 ****");
        assertThat(MaskingUtils.maskAddress(null)).isNull();
    }

    @Test
    void maskPhone_hidesMiddle_withOrWithoutHyphen() {
        assertThat(MaskingUtils.maskPhone("010-1234-5678")).isEqualTo("010-****-5678");
        assertThat(MaskingUtils.maskPhone("01012345678")).isEqualTo("010-****-5678");
        assertThat(MaskingUtils.maskPhone("021234567")).isEqualTo("02-****-4567");
    }

    @Test
    void maskPhone_tooShortOrNull() {
        assertThat(MaskingUtils.maskPhone("12345")).isEqualTo("****");
        assertThat(MaskingUtils.maskPhone(null)).isNull();
    }

    @Test
    void maskName_showsFirstCharacterOnly() {
        assertThat(MaskingUtils.maskName("김민준")).isEqualTo("김**");
        assertThat(MaskingUtils.maskName("John Smith")).isEqualTo("J**");
        assertThat(MaskingUtils.maskName("🐱고양이")).isEqualTo("🐱**");
        assertThat(MaskingUtils.maskName(null)).isNull();
    }
}
