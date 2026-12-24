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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 접속 IP 헤더(X-Forwarded-For)를 꾸며도 기록·잠금·IP별 제한이 속지 않는지 실제 서버로 확인한다. 헤더 처리는 Tomcat이 해서
 * MockMvc로는 볼 수 없다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.hikari.maximum-pool-size=5", "app.auth.login-ip-failure-limit=6"})
@Tag(TestTags.INTEGRATION)
class ClientIpIntegrationTest {

    /** 잠금 테스트(5회 실패)보다 커야 한다. */
    private static final int IP_FAILURE_LIMIT = 6;

    @LocalServerPort
    private int port;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final HttpClient client = HttpClient.newHttpClient();
    private final List<String> emails = new ArrayList<>();
    private final String email = newEmail();

    @AfterEach
    void cleanUp() {
        emails.forEach(each -> jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_email_hash = ?",
                userService.hashEmail(each)));
    }

    private String newEmail() {
        String created = "client-ip-" + UUID.randomUUID() + "@test.com";
        emails.add(created);
        return created;
    }

    private int login(String forwardedFor) throws Exception {
        return login(email, forwardedFor);
    }

    private int login(String email, String forwardedFor) throws Exception {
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

    /** 계정을 바꿔 가며 틀려도 같은 IP의 실패를 합쳐 센다. 거절한 시도는 이력에 남기지 않는다 (ADR 0046). */
    @Test
    void tooManyFailuresFromOneIp_rejectsUntilWindowPasses() throws Exception {
        for (int i = 0; i < IP_FAILURE_LIMIT; i++) {
            assertThat(login(newEmail(), "203.0.113.20")).isEqualTo(401);
        }

        assertThat(login(newEmail(), "203.0.113.20")).isEqualTo(429);
        assertThat(login(newEmail(), "203.0.113.21")).isEqualTo(401);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_user_login_history WHERE client_ip = ?",
                Integer.class, "203.0.113.20")).isEqualTo(IP_FAILURE_LIMIT);

        jdbcTemplate.update("UPDATE tb_user_login_history SET created_at = created_at - interval '10 minutes' "
                + "WHERE client_ip = ?", "203.0.113.20");
        assertThat(login(newEmail(), "203.0.113.20")).isEqualTo(401);
    }

    /** IPv6는 한 사람이 /64 안의 주소를 마음대로 쓸 수 있어 /64로 합쳐 센다. */
    @Test
    void tooManyFailuresFromOneIpv6Network_rejectsWholeNetwork() throws Exception {
        for (int i = 0; i < IP_FAILURE_LIMIT; i++) {
            assertThat(login(newEmail(), "2001:db8:1:2::" + (i + 1))).isEqualTo(401);
        }

        assertThat(login(newEmail(), "2001:db8:1:2:abcd::9")).isEqualTo(429);
        assertThat(login(newEmail(), "2001:db8:1:3::1")).isEqualTo(401);
    }
}
