package com.delivery.global.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** RFC 6238·4648의 예시 값과 허용 범위·재사용 거부를 확인한다. */
class TotpUtilsTest {

    /** RFC 6238 부록 B의 SHA-1 비밀키. */
    private static final byte[] RFC_KEY = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
    private static final String SECRET = TotpUtils.base32Encode(RFC_KEY);
    /** 30초 칸 중간 시각. */
    private static final Instant NOW = Instant.ofEpochSecond(1_800_000_015L);

    @Test
    void code_matchesRfc6238Vectors_lastSixDigits() {
        long[] times = {59, 1111111109, 1111111111, 1234567890, 2000000000, 20000000000L};
        String[] expected = {"287082", "081804", "050471", "005924", "279037", "353130"};
        for (int i = 0; i < times.length; i++) {
            assertThat(TotpUtils.code(RFC_KEY, TotpUtils.step(Instant.ofEpochSecond(times[i])))).isEqualTo(expected[i]);
        }
    }

    @Test
    void base32_matchesRfc4648Vectors() {
        String[][] vectors = {{"", ""}, {"f", "MY"}, {"fo", "MZXQ"}, {"foo", "MZXW6"}, {"foob", "MZXW6YQ"},
                {"fooba", "MZXW6YTB"}, {"foobar", "MZXW6YTBOI"}};
        for (String[] vector : vectors) {
            byte[] plain = vector[0].getBytes(StandardCharsets.US_ASCII);
            assertThat(TotpUtils.base32Encode(plain)).isEqualTo(vector[1]);
            assertThat(TotpUtils.base32Decode(vector[1])).isEqualTo(plain);
        }
    }

    @Test
    void generateSecret_is160Bits_andRandom() {
        String first = TotpUtils.generateSecret();
        assertThat(TotpUtils.base32Decode(first)).hasSize(20);
        assertThat(TotpUtils.generateSecret()).isNotEqualTo(first);
    }

    @Test
    void matchStep_allowsOneStepEitherSide_rejectsTwo() {
        long now = TotpUtils.step(NOW);
        for (long offset = -1; offset <= 1; offset++) {
            assertThat(TotpUtils.matchStep(SECRET, TotpUtils.code(RFC_KEY, now + offset), NOW, null))
                    .hasValue(now + offset);
        }
        assertThat(TotpUtils.matchStep(SECRET, TotpUtils.code(RFC_KEY, now - 2), NOW, null)).isEmpty();
        assertThat(TotpUtils.matchStep(SECRET, TotpUtils.code(RFC_KEY, now + 2), NOW, null)).isEmpty();
    }

    @Test
    void matchStep_rejectsUsedStepAndEarlier() {
        long now = TotpUtils.step(NOW);
        assertThat(TotpUtils.matchStep(SECRET, TotpUtils.code(RFC_KEY, now), NOW, now)).isEmpty();
        assertThat(TotpUtils.matchStep(SECRET, TotpUtils.code(RFC_KEY, now - 1), NOW, now)).isEmpty();
        assertThat(TotpUtils.matchStep(SECRET, TotpUtils.code(RFC_KEY, now + 1), NOW, now)).hasValue(now + 1);
    }
}
