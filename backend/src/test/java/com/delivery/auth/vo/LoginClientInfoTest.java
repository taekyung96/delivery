package com.delivery.auth.vo;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class LoginClientInfoTest {

    @ParameterizedTest
    @CsvSource({
            "203.0.113.9, 203.0.113.9",
            "2001:db8::7, 2001:db8::7",
            "0:0:0:0:0:0:0:1, 0:0:0:0:0:0:0:1",
            "unknown, 0.0.0.0",
            "evil.example.com, 0.0.0.0",
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa, 0.0.0.0",
            "::::::::::::::::::::::::::::::::::::::::::::::::::::::::::::, 0.0.0.0"})
    void from_keepsOnlyIpAddress(String remoteAddr, String expected) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddr);

        assertThat(LoginClientInfo.from(request).clientIp()).isEqualTo(expected);
    }
}
