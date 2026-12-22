package com.delivery.adminrole;

import com.delivery.adminrole.service.AdminStaffService;
import com.delivery.support.AdminContext;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.delivery.auth.jwt.JwtProvider;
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

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 커밋이 필요한 권한 테스트. 테스트가 만든 계정·권한만 바꾸고 끝나면 지운다 — 기존 마스터는 건드리지 않는다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class AdminRoleConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private AdminStaffService staffService;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private DataSource dataSource;

    private final String marker = "it" + UUID.randomUUID().toString().substring(0, 8);
    private final List<Long> userIds = new ArrayList<>();

    private Long newMaster() {
        String email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long id = userService.findCredentialByEmail(email).orElseThrow().userId();
        userIds.add(id);
        return id;
    }

    @AfterEach
    void cleanUp() {
        for (Long id : userIds) {
            jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ? OR target_user_id = ?", id, id);
            jdbc.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", id);
            jdbc.update("DELETE FROM tb_user_password_history WHERE user_id = ?", id);
        }
        userIds.forEach(id -> jdbc.update("DELETE FROM tb_user WHERE user_id = ?", id));
        jdbc.update("DELETE FROM tb_admin_role_menu WHERE admin_role_id IN "
                + "(SELECT admin_role_id FROM tb_admin_role WHERE role_name LIKE ?)", marker + "%");
        jdbc.update("DELETE FROM tb_admin_role WHERE role_name LIKE ?", marker + "%");
    }

    /** 마스터 권한 행을 잡아 두 요청을 같은 지점에 세운 뒤 함께 놓는다. */
    @Test
    void twoMastersSuspendingEachOther_onlyOneSucceeds() throws Exception {
        Long first = newMaster();
        Long second = newMaster();
        CompletableFuture<Boolean> a;
        CompletableFuture<Boolean> b;
        try (Connection holder = dataSource.getConnection()) {
            holder.setAutoCommit(false);
            holder.createStatement()
                    .executeQuery("SELECT admin_role_id FROM tb_admin_role WHERE master_yn = 'Y' FOR UPDATE");
            a = CompletableFuture.supplyAsync(() -> suspend(first, second));
            b = CompletableFuture.supplyAsync(() -> suspend(second, first));
            Thread.sleep(1500);
            assertThat(a.isDone() || b.isDone()).isFalse();
            holder.rollback();
        }

        assertThat(List.of(a.get(), b.get())).containsExactlyInAnyOrder(true, false);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_user WHERE user_status = 'SUSPENDED' "
                + "AND user_id IN (?, ?)", Long.class, first, second)).isEqualTo(1);
    }

    private boolean suspend(Long actor, Long target) {
        AdminContext.login(actor);
        try {
            staffService.suspend(actor, target);
            return true;
        } catch (com.delivery.global.exception.BusinessException e) {
            return false;
        } finally {
            AdminContext.clear();
        }
    }

    @Test
    void storedIdempotentResponse_isNotReplayedAfterPermissionRemoved() throws Exception {
        Long id = newMaster();
        Long roleId = jdbc.queryForObject("INSERT INTO tb_admin_role (role_name, role_level) VALUES (?, 2) "
                + "RETURNING admin_role_id", Long.class, marker + "a");
        jdbc.update("INSERT INTO tb_admin_role_menu (admin_role_id, menu_code) VALUES (?, 'STAFF')", roleId);
        jdbc.update("UPDATE tb_user SET admin_role_id = ? WHERE user_id = ?", roleId, id);
        Cookie access = new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(id, UserRole.ADMIN, false));
        String key = UUID.randomUUID().toString();
        String body = "{\"roleName\":\"%sb\",\"level\":3,\"menuCodes\":[\"STAFF\"]}".formatted(marker);

        assertThat(createRole(access, key, body)).isEqualTo(200);
        assertThat(createRole(access, key, body)).isEqualTo(200);
        jdbc.update("DELETE FROM tb_admin_role_menu WHERE admin_role_id = ?", roleId);
        assertThat(createRole(access, key, body)).isEqualTo(403);
    }

    private int createRole(Cookie access, String key, String body) throws Exception {
        return mockMvc.perform(post("/api/admin/roles").with(csrf()).cookie(access)
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getStatus();
    }
}
