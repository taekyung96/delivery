package com.delivery.auth;

import com.delivery.support.TestTags;
import com.delivery.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 접속 IP 헤더(X-Forwarded-For)를 꾸며도 기록과 잠금이 속지 않는지 실제 서버로 확인한다. 헤더 처리는 Tomcat이 해서
 * MockMvc로는 볼 수 없다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.hikari.maximum-pool-size=5")
@Tag(TestTags.INTEGRATION)
class ClientIpIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final HttpClient client = HttpClient.newHttpClient();
    private final String email = "client-ip-" + UUID.randomUUID() + "@test.com";

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_email_hash = ?",
                userService.hashEmail(email));
    }

    private int login(String forwardedFor) throws Exception {
        String csrf = UUID.randomUUID().toString();
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                        .header("Content-Type", "application/json")
                        .header("Cookie", "XSRF-TOKEN=" + csrf)
                        .header("X-XSRF-TOKEN", csrf)
                        .header("X-Forwarded-For", forwardedFor)
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"email\":\"%s\",\"password\":\"wrong-password\"}".formatted(email)))
                        .build(), HttpResponse.BodyHandlers.ofString())
                .statusCode();
    }

    @Test
    void forwardedFor_recordsAddressAddedByProxy_notOneSentByClient() throws Exception {
        assertThat(login("198.51.100.1, 203.0.113.9")).isEqualTo(401);

        assertThat(jdbcTemplate.queryForList("SELECT client_ip FROM tb_user_login_history WHERE user_email_hash = ?",
                String.class, userService.hashEmail(email))).containsExactly("203.0.113.9");
    }

    @Test
    void invalidForwardedFor_stillLocksAfterFiveFailures() throws Exception {
        for (int i = 0; i < 4; i++) {
            assertThat(login("a".repeat(60))).isEqualTo(401);
        }
        assertThat(login("a".repeat(60))).isEqualTo(423);
    }
}
