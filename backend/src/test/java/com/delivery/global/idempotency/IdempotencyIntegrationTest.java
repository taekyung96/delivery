package com.delivery.global.idempotency;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.retention.service.RetentionService;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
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
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 멱등 키(ADR 0021)를 메뉴 추가 API로 확인한다 — 같은 키 재요청은 1건만 저장되고 처음 응답을 그대로 받는다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class IdempotencyIntegrationTest {

    private static final String MENU = "{\"menuName\":\"후라이드치킨\",\"menuDescription\":null,\"menuPrice\":17000}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private StoreService storeService;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private RetentionService retentionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id IN (SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN "
                    + "(SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    /** 가게가 있는 사장님을 만들고 Access 토큰 쿠키를 돌려준다. */
    private Cookie ownerWithStore() {
        Long userId = userService.createOwnerWithPassword("idem-" + UUID.randomUUID() + "@test.com", "OwnerPass1!", "사장님")
                .userId();
        createdUserIds.add(userId);
        storeService.saveMyStore(userId, new StoreSaveRequestVo("가게", Set.of("CHICKEN"), 0L, 0L));
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, UserRole.OWNER, false));
    }

    private ResultActions createMenu(Cookie access, String key, String body) throws Exception {
        var request = post("/api/owner/menus").with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON).content(body);
        if (key != null) {
            request.header(IdempotencyInterceptor.HEADER, key);
        }
        return mockMvc.perform(request);
    }

    private long menuCount(Cookie access) {
        Long userId = jwtProvider.parse(access.getValue()).orElseThrow().userId();
        return jdbcTemplate.queryForObject(
                "SELECT count(*) FROM tb_menu m JOIN tb_store s ON s.store_id = m.store_id WHERE s.owner_user_id = ?",
                Long.class, userId);
    }

    @Test
    void sameKeyTwice_savesOnce_andReplaysFirstResponse() throws Exception {
        Cookie access = ownerWithStore();
        String key = UUID.randomUUID().toString();

        String first = createMenu(access, key, MENU).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String second = createMenu(access, key, MENU).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(second).isEqualTo(first);
        assertThat(menuCount(access)).isEqualTo(1);
        // DB에는 응답이 암호문으로만 남는다
        assertThat(jdbcTemplate.queryForObject("SELECT response_body_enc FROM tb_idempotency_key WHERE idempotency_key = ?",
                String.class, key)).startsWith("v1:").doesNotContain("후라이드치킨");
    }

    @Test
    void retention_deletesOnlyKeysOver24Hours() throws Exception {
        Cookie access = ownerWithStore();
        String old = UUID.randomUUID().toString();
        String recent = UUID.randomUUID().toString();
        createMenu(access, old, MENU).andExpect(status().isOk());
        createMenu(access, recent, MENU).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE tb_idempotency_key SET created_at = now() - interval '25 hours' "
                + "WHERE idempotency_key = ?", old);
        jdbcTemplate.update("UPDATE tb_idempotency_key SET created_at = now() - interval '23 hours' "
                + "WHERE idempotency_key = ?", recent);

        retentionService.deleteOldIdempotencyKeys();

        assertThat(jdbcTemplate.queryForList("SELECT idempotency_key FROM tb_idempotency_key WHERE user_id = ?",
                String.class, createdUserIds.getFirst())).containsExactly(recent);
    }

    @Test
    void differentKeys_saveTwice() throws Exception {
        Cookie access = ownerWithStore();

        createMenu(access, UUID.randomUUID().toString(), MENU).andExpect(status().isOk());
        createMenu(access, UUID.randomUUID().toString(), MENU).andExpect(status().isOk());

        assertThat(menuCount(access)).isEqualTo(2);
    }

    @Test
    void missingOrMalformedKey_rejected() throws Exception {
        Cookie access = ownerWithStore();

        createMenu(access, null, MENU).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        createMenu(access, "short", MENU).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        assertThat(menuCount(access)).isZero();
    }

    @Test
    void failedRequest_releasesKey_soSameKeyCanRetry() throws Exception {
        Cookie access = ownerWithStore();
        String key = UUID.randomUUID().toString();

        createMenu(access, key, "{\"menuName\":\"\",\"menuDescription\":null,\"menuPrice\":17000}")
                .andExpect(status().isBadRequest());
        createMenu(access, key, MENU).andExpect(status().isOk());

        assertThat(menuCount(access)).isEqualTo(1);
    }

    @Test
    void sameKey_differentUsers_areIndependent() throws Exception {
        Cookie first = ownerWithStore();
        Cookie second = ownerWithStore();
        String key = UUID.randomUUID().toString();

        createMenu(first, key, MENU).andExpect(status().isOk());
        createMenu(second, key, MENU).andExpect(status().isOk());

        assertThat(menuCount(first)).isEqualTo(1);
        assertThat(menuCount(second)).isEqualTo(1);
    }

    @Test
    void keyStillInProgress_returnsConflict() throws Exception {
        Cookie access = ownerWithStore();
        Long userId = jwtProvider.parse(access.getValue()).orElseThrow().userId();
        String key = UUID.randomUUID().toString();
        // 먼저 온 같은 키 요청이 아직 처리 중인 상황을 만든다
        jdbcTemplate.update("INSERT INTO tb_idempotency_key "
                + "(user_id, idempotency_key, request_method, request_path, request_hash) "
                + "VALUES (?, ?, 'POST', '/api/owner/menus', encode(sha256(convert_to(?, 'UTF8')), 'hex'))",
                userId, key, "\n" + MENU);

        createMenu(access, key, MENU).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("REQUEST_IN_PROGRESS"));
        assertThat(menuCount(access)).isZero();
    }

    @Test
    void completedKey_withOtherBody_returnsKeyConflict() throws Exception {
        Cookie access = ownerWithStore();
        String key = UUID.randomUUID().toString();
        createMenu(access, key, MENU).andExpect(status().isOk());

        createMenu(access, key, MENU.replace("17000", "18000")).andExpect(status().is(422))
                .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_KEY_CONFLICT"));
        assertThat(menuCount(access)).isEqualTo(1);
    }

    @Test
    void tooLargeBody_isRejected() throws Exception {
        Cookie access = ownerWithStore();
        String body = MENU.replace("후라이드치킨", "a".repeat(RepeatableBodyRequest.MAX_BODY_BYTES));

        createMenu(access, UUID.randomUUID().toString(), body).andExpect(status().isBadRequest());
        assertThat(menuCount(access)).isZero();
    }

    @Test
    void completedKey_usedForOtherApi_returnsKeyConflict() throws Exception {
        Cookie access = ownerWithStore();
        String key = UUID.randomUUID().toString();
        createMenu(access, key, MENU).andExpect(status().isOk());

        assertCategoryKeyConflict(access, key);
    }

    @Test
    void inProgressKey_usedForOtherApi_returnsKeyConflict() throws Exception {
        Cookie access = ownerWithStore();
        Long userId = jwtProvider.parse(access.getValue()).orElseThrow().userId();
        String key = UUID.randomUUID().toString();
        jdbcTemplate.update("INSERT INTO tb_idempotency_key (user_id, idempotency_key, request_method, request_path) "
                + "VALUES (?, ?, 'POST', '/api/owner/menus')", userId, key);

        assertCategoryKeyConflict(access, key);
    }

    /** 메뉴 추가에 쓴 키를 카테고리 추가에 다시 쓰면 422로 막히고 저장되지 않는지 확인한다. */
    private void assertCategoryKeyConflict(Cookie access, String key) throws Exception {
        mockMvc.perform(post("/api/owner/menu-categories").with(csrf()).cookie(access)
                        .header(IdempotencyInterceptor.HEADER, key)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"menuCategoryName\":\"치킨\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_KEY_CONFLICT"));
        Long userId = jwtProvider.parse(access.getValue()).orElseThrow().userId();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_menu_category c "
                + "JOIN tb_store s ON s.store_id = c.store_id WHERE s.owner_user_id = ?", Long.class, userId)).isZero();
    }
}
