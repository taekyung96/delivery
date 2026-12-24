package com.delivery.global.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class IpUtilsTest {

    @ParameterizedTest
    @CsvSource({
            "' 203.0.113.7 ', 203.0.113.7",
            "203.0.113.7/32, 203.0.113.7",
            "198.51.100.9/24, 198.51.100.0/24",
            "198.51.100.200/25, 198.51.100.128/25",
            "2001:db8::1, 2001:db8:0:0:0:0:0:1",
            "2001:db8:1:2:3::/48, 2001:db8:1:0:0:0:0:0/48"})
    void normalizeRange_returnsStartOfRange(String raw, String expected) {
        assertThat(IpUtils.normalizeRange(raw)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "198.51.100", "256.1.1.1", "010.1.1.1", "example.com", "1.1.1.1/", "1.1.1.1/33",
            "1.1.1.1/-1", "1.1.1.1/24/24", "0.0.0.0", "0.0.0.0/0", "10.0.0.0/8", "::", "::/0", "fe80::1%eth0", ":::"})
    void normalizeRange_rejectsInvalidOrTooWide(String raw) {
        assertThat(IpUtils.normalizeRange(raw)).isEmpty();
    }

    @Test
    void contains_matchesOnlyInsideRange() {
        assertThat(IpUtils.contains("198.51.100.0/24", "198.51.100.255")).isTrue();
        assertThat(IpUtils.contains("198.51.100.0/24", "198.51.101.0")).isFalse();
        assertThat(IpUtils.contains("203.0.113.7", "203.0.113.7")).isTrue();
        assertThat(IpUtils.contains("203.0.113.7", "203.0.113.70")).isFalse();
        assertThat(IpUtils.contains("2001:db8:1:0:0:0:0:0/48", "2001:db8:1:ffff::9")).isTrue();
        assertThat(IpUtils.contains("198.51.100.0/24", "2001:db8::1")).isFalse();
        assertThat(IpUtils.contains("198.51.100.0/24", "999.1.1.1")).isFalse();
    }
}
