package com.delivery.order.service.impl;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class OrderNoGeneratorTest {

    @Test
    void generate_usesKoreanDateAndUnambiguousSuffix() {
        // UTC 12-21 15:30 = 한국 12-22 00:30
        OrderNoGenerator generator = new OrderNoGenerator(
                Clock.fixed(Instant.parse("2026-12-21T15:30:00Z"), ZoneOffset.UTC));

        for (int i = 0; i < 200; i++) {
            assertThat(generator.generate()).matches("20261222-[2-9A-HJ-NP-Z]{6}");
        }
    }
}
