package com.delivery.auth;

import com.delivery.global.util.CryptoUtils;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import com.delivery.support.TestTags;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Refresh 토큰 재사용·동시 재발급이 실제 DB 커밋까지 반영되는지 확인한다.
 * {@code @Transactional}을 붙이지 않는다 — 테스트가 끝나고 롤백되면 noRollbackFor로 커밋되는 전체 폐기와
 * 동시 재발급 시나리오를 검증할 수 없다. 대신 각 테스트가 만든 회원·토큰을 직접 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class RefreshTokenConcurrencyIntegrationTest {

    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long userId;

    /** 사장님 계정을 하나 등록하고 userId를 기억해 둔다(정리용). */
    private String registerOwner() {
        String email = "concurrency-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, PASSWORD, "동시성 테스트 사장님");
        userId = response.userId();
        return email;
    }

    @AfterEach
    void cleanUp() {
        if (userId != null) {
            // 로그인마다 tb_user_login_history에 이력이 남아(REQUIRES_NEW로 커밋) FK가 걸리므로 먼저 지운다
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private MvcResult login(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andReturn();
    }

    private Cookie cookie(MvcResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertThat(cookie).as(name + " 쿠키").isNotNull();
        return cookie;
    }

    private MvcResult refresh(Cookie refreshCookie) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(refreshCookie)).andReturn();
    }

    @Test
    void reuseAfterGraceWindow_revokesAll_andCommits() throws Exception {
        String email = registerOwner();
        Cookie r1 = cookie(login(email), "REFRESH_TOKEN");

        MvcResult rotated = refresh(r1);
        assertThat(rotated.getResponse().getStatus()).isEqualTo(200);
        Cookie r2 = cookie(rotated, "REFRESH_TOKEN");

        // 유예 시간(10초)이 지난 것처럼 r1이 폐기된 시각을 과거로 되돌린다
        String r1Hash = CryptoUtils.sha256Hex(r1.getValue());
        jdbcTemplate.update(
                "UPDATE tb_refresh_token SET updated_at = now() - interval '1 minute' WHERE token_hash = ?", r1Hash);

        MvcResult reused = refresh(r1);
        assertThat(reused.getResponse().getStatus()).isEqualTo(401);

        List<String> revokedFlags = jdbcTemplate.queryForList(
                "SELECT revoked_yn FROM tb_refresh_token WHERE user_id = ?", String.class, userId);
        assertThat(revokedFlags).isNotEmpty().allMatch("Y"::equals);

        assertThat(refresh(r2).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void reuseWithinGraceWindow_doesNotRevokeAll() throws Exception {
        String email = registerOwner();
        Cookie r1 = cookie(login(email), "REFRESH_TOKEN");

        MvcResult rotated = refresh(r1);
        assertThat(rotated.getResponse().getStatus()).isEqualTo(200);
        Cookie r2 = cookie(rotated, "REFRESH_TOKEN");

        // r1은 방금 교체됐으므로(유예 10초 안) 재사용해도 r2까지 폐기하지 않는다
        assertThat(refresh(r1).getResponse().getStatus()).isEqualTo(401);
        assertThat(refresh(r2).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void concurrentRefreshWithSameToken_onlyOneSucceeds() throws Exception {
        String email = registerOwner();
        Cookie r1 = cookie(login(email), "REFRESH_TOKEN");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();
        List<Cookie> successCookies = Collections.synchronizedList(new ArrayList<>());

        Runnable task = () -> {
            try {
                ready.countDown();
                start.await();
                MvcResult result = refresh(r1);
                if (result.getResponse().getStatus() == 200) {
                    successCount.incrementAndGet();
                    successCookies.add(cookie(result, "REFRESH_TOKEN"));
                } else {
                    failureCount.incrementAndGet();
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };

        executor.submit(task);
        executor.submit(task);
        ready.await();
        start.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failureCount.get()).isEqualTo(1);
        // 동시 재발급에서 이긴 쪽의 새 토큰은 이후에도 정상적으로 재발급돼야 한다(전체 폐기되지 않았어야 함)
        assertThat(refresh(successCookies.get(0)).getResponse().getStatus()).isEqualTo(200);
    }
}
