package com.delivery.code;

import com.delivery.global.idempotency.IdempotencyKeyStore;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영자 공통 코드 관리 API. 바꾼 코드는 모두 롤백된다.
 */
@Tag(TestTags.INTEGRATION)
class CodeAdminApiIntegrationTest extends AdminQueryIntegrationSupport {

    private static final String BASE = "/api/admin/codes/STORE_CATEGORY";

    /** 멱등 키는 별도 트랜잭션이라 커밋 전의 운영자를 참조할 수 없어 대역을 쓴다. */
    @MockitoBean
    private IdempotencyKeyStore idempotencyKeyStore;

    private ResultActions send(Cookie access, HttpMethod method, String url, String body) throws Exception {
        entityManager.flush();
        entityManager.clear();
        var builder = request(method, url).with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON).content(body);
        ResultActions result = mockMvc.perform(access == null ? builder : builder.cookie(access));
        entityManager.flush();
        return result;
    }

    private List<String> codes(String groupCode) {
        return jdbcTemplate.queryForList(
                "SELECT code FROM tb_code WHERE group_code = ? ORDER BY sort_order, code", String.class, groupCode);
    }

    private List<String> auditsOf(String action) {
        return jdbcTemplate.queryForList("SELECT target_name || ' | ' || audit_detail FROM tb_admin_audit_log "
                + "WHERE audit_action = ? ORDER BY admin_audit_log_id DESC", String.class, action);
    }

    private static String createBody(String code, String name) {
        return "{\"code\":\"" + code + "\",\"codeName\":\"" + name + "\"}";
    }

    @Test
    void groups_listsOnlyManagedOnes_withCounts() throws Exception {
        fetch(adminCookie(), "/api/admin/codes")
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].groupCode").value("STORE_CATEGORY"))
                .andExpect(jsonPath("$.data[0].groupName").value("가게 분류"))
                .andExpect(jsonPath("$.data[0].count").value(codes("STORE_CATEGORY").size()))
                .andExpect(jsonPath("$.data[1].groupCode").value("REJECT_REASON"))
                .andExpect(jsonPath("$.data[2].groupCode").value("CANCEL_REASON"));
    }

    @Test
    void unmanagedGroup_isNotFound() throws Exception {
        Cookie admin = adminCookie();
        send(admin, HttpMethod.POST, "/api/admin/codes/ORDER_STATUS", createBody("A", "가"))
                .andExpect(status().isNotFound());
        send(admin, HttpMethod.PATCH, "/api/admin/codes/ORDER_STATUS/PAID", "{\"use\":false}")
                .andExpect(status().isNotFound());
        send(admin, HttpMethod.PUT, "/api/admin/codes/ORDER_STATUS/order", "{\"codes\":[]}")
                .andExpect(status().isNotFound());
    }

    @Test
    void create_trimsName_appendsLast_andRecords() throws Exception {
        send(adminCookie(), HttpMethod.POST, BASE, createBody("IT_NEW", "  닭강정  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.codeName").value("닭강정"))
                .andExpect(jsonPath("$.data.use").value(true));

        assertThat(codes("STORE_CATEGORY")).last().isEqualTo("IT_NEW");
        assertThat(auditsOf("CODE_CREATE")).first().isEqualTo("가게 분류 · 닭강정 | 코드 값 IT_NEW");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "1A", "_A", "A-B", "A B", "ABCDEFGHIJKLMNOPQRSTUVWXYZ_1234"})
    void create_badCodeValue_rejected(String code) throws Exception {
        send(adminCookie(), HttpMethod.POST, BASE, createBody(code, "이름"))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
        assertThat(codes("STORE_CATEGORY")).doesNotContain(code);
    }

    @Test
    void create_duplicateCodeOrBadName_rejected() throws Exception {
        Cookie admin = adminCookie();
        send(admin, HttpMethod.POST, BASE, createBody("CHICKEN", "닭강정"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("이미 있는 코드 값이에요"));
        send(admin, HttpMethod.POST, BASE, createBody("IT_NEW", "   ")).andExpect(status().isBadRequest());
        send(admin, HttpMethod.POST, BASE, createBody("IT_NEW", "가".repeat(51))).andExpect(status().isBadRequest());
    }

    @Test
    void update_renameAndToggle_recordsBeforeAndAfter() throws Exception {
        Cookie admin = adminCookie();
        send(admin, HttpMethod.PATCH, BASE + "/CHICKEN", "{\"codeName\":\" 통닭 \"}")
                .andExpect(jsonPath("$.data.codeName").value("통닭"))
                .andExpect(jsonPath("$.data.use").value(true));
        assertThat(auditsOf("CODE_UPDATE")).first().isEqualTo("가게 분류 · 통닭 | 이름: 치킨 → 통닭");

        send(admin, HttpMethod.PATCH, BASE + "/PIZZA", "{\"use\":false}")
                .andExpect(jsonPath("$.data.use").value(false));
        assertThat(auditsOf("CODE_UPDATE")).contains("가게 분류 · 피자 | 사용 → 사용 안 함");

        send(admin, HttpMethod.PATCH, BASE + "/NOT_A_CODE", "{\"use\":false}").andExpect(status().isNotFound());
    }

    @Test
    void update_lastActiveCode_cannotBeDisabled() throws Exception {
        jdbcTemplate.update("UPDATE tb_code SET use_yn = 'N' WHERE group_code = 'STORE_CATEGORY' "
                + "AND code <> 'CHICKEN'");

        send(adminCookie(), HttpMethod.PATCH, BASE + "/CHICKEN", "{\"use\":false}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CODE_LAST_ACTIVE"));
    }

    @Test
    void order_savesWholeList_andRecords() throws Exception {
        List<String> reversed = codes("STORE_CATEGORY").reversed();

        send(adminCookie(), HttpMethod.PUT, BASE + "/order", orderBody(reversed))
                .andExpect(jsonPath("$.data[0].code").value(reversed.getFirst()));

        assertThat(codes("STORE_CATEGORY")).isEqualTo(reversed);
        assertThat(auditsOf("CODE_UPDATE")).first().isEqualTo("가게 분류 | 순서 변경");
    }

    @Test
    void order_missingUnknownOrRepeated_rejected() throws Exception {
        Cookie admin = adminCookie();
        List<String> all = codes("STORE_CATEGORY");
        List<String> missing = all.subList(1, all.size());
        List<String> unknown = new java.util.ArrayList<>(missing);
        unknown.add("NOT_A_CODE");
        List<String> repeated = new java.util.ArrayList<>(all);
        repeated.add(all.getFirst());

        for (List<String> list : List.of(missing, unknown, repeated)) {
            send(admin, HttpMethod.PUT, BASE + "/order", orderBody(list))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("CODE_LIST_CHANGED"));
        }
        assertThat(codes("STORE_CATEGORY")).isEqualTo(all);
    }

    @Test
    void ownerAndAnonymous_cannotAccess() throws Exception {
        Cookie owner = cookie(createOwner(marker), UserRole.OWNER);
        for (Cookie access : new Cookie[] {owner, null}) {
            int expected = access == null ? 401 : 403;
            send(access, HttpMethod.GET, "/api/admin/codes", "").andExpect(status().is(expected));
            send(access, HttpMethod.POST, BASE, createBody("IT_NEW", "가")).andExpect(status().is(expected));
            send(access, HttpMethod.PATCH, BASE + "/CHICKEN", "{\"use\":false}").andExpect(status().is(expected));
            send(access, HttpMethod.PUT, BASE + "/order", "{\"codes\":[]}").andExpect(status().is(expected));
        }
    }

    private static String orderBody(List<String> codes) {
        return "{\"codes\":[" + String.join(",", codes.stream().map(code -> "\"" + code + "\"").toList()) + "]}";
    }
}
