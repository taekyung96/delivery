package com.delivery.ipaccess;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.ipaccess.vo.IpAccessCreateRequestVo;
import com.delivery.support.AdminContext;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 운영자 접속 IP 제한(ADR 0045). 설정과 목록은 테스트 트랜잭션과 함께 롤백된다. */
@Tag(TestTags.INTEGRATION)
class IpAccessIntegrationTest extends AdminQueryIntegrationSupport {

    private static final String URL = "/api/admin/ip-access";
    private static final String MINE = "203.0.113.7";
    private static final String OTHER = "192.0.2.81";

    @Autowired
    private IpAccessService ipAccessService;

    private String email;
    private Long adminId;
    private Cookie master;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("UPDATE tb_system_setting SET setting_value = 'N' "
                + "WHERE setting_key IN ('ADMIN_IP_RESTRICTED', 'ADMIN_OTP_ENABLED')");
        jdbcTemplate.update("DELETE FROM tb_admin_allowed_ip");
        email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        adminId = userService.findCredentialByEmail(email).orElseThrow().userId();
        master = cookie(adminId, UserRole.ADMIN);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String ip, String body) throws Exception {
        entityManager.flush();
        entityManager.clear();
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request.with(csrf()).cookie(master).with(r -> {
            r.setRemoteAddr(ip);
            return r;
        }));
    }

    /** 멱등 키는 별도 트랜잭션에 저장돼 롤백되는 테스트의 회원을 볼 수 없으므로 추가는 서비스를 직접 부른다. */
    private void add(String ip) {
        AdminContext.login(adminId);
        try {
            ipAccessService.add(adminId, new IpAccessCreateRequestVo(ip, "사무실"));
        } finally {
            AdminContext.clear();
        }
    }

    private void assertAddFails(String ip, ErrorCode code) {
        assertThatThrownBy(() -> add(ip)).isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(code);
    }

    private ResultActions enable(boolean on) throws Exception {
        return send(put(URL + "/enabled"), MINE, "{\"enabled\":" + on + "}");
    }

    private Long idOf(String ip) {
        entityManager.flush();
        return jdbcTemplate.queryForObject("SELECT admin_allowed_ip_id FROM tb_admin_allowed_ip WHERE allowed_ip = ?",
                Long.class, ip);
    }

    @Test
    void turnOn_requiresMyIpInList_thenBlocksOtherIps() throws Exception {
        enable(true).andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("IP_NOT_LISTED"));

        add("203.0.113.9/24");
        enable(true).andExpect(status().isOk());

        send(get(URL), MINE, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.myIp").value(MINE))
                .andExpect(jsonPath("$.data.myIpListed").value(true))
                .andExpect(jsonPath("$.data.items[0].ip").value("203.0.113.0/24"))
                .andExpect(jsonPath("$.data.items[0].mine").value(true));
        // 메뉴가 없는 API와 /api/admin 밖의 운영자 API도 막는다
        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
                get(URL), get("/api/admin/me/menus"), get("/api/admin/orders"), post("/api/auth/activity")}) {
            send(request, OTHER, null).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("IP_NOT_ALLOWED"))
                    .andExpect(jsonPath("$.error.details.clientIp").value(OTHER));
        }
        send(post("/api/auth/password"), OTHER,
                "{\"currentPassword\":\"AdminPass1!\",\"newPassword\":\"AdminPass2!\"}")
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("IP_NOT_ALLOWED"));

        enable(false).andExpect(status().isOk());
        send(get("/api/admin/me/menus"), OTHER, null).andExpect(status().isOk());
    }

    @Test
    void enabled_doesNotBlockOwnerOrPublicApi() throws Exception {
        add(MINE);
        enable(true).andExpect(status().isOk());
        Cookie owner = cookie(createOwner(marker), UserRole.OWNER);

        fetch(owner, "/api/auth/me").andExpect(status().isOk());
        mockMvc.perform(get("/api/stores")).andExpect(status().isOk());
    }

    @Test
    void enabled_myIpCannotBeDeleted_othersCan() throws Exception {
        add(MINE);
        add("198.51.100.0/24");
        enable(true).andExpect(status().isOk());

        send(delete(URL + "/ips/" + idOf(MINE)), MINE, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("IP_IN_USE"));
        send(delete(URL + "/ips/" + idOf("198.51.100.0/24")), MINE, null).andExpect(status().isOk());
        enable(false).andExpect(status().isOk());
        send(delete(URL + "/ips/" + idOf(MINE)), MINE, null).andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForList("SELECT audit_action FROM tb_admin_audit_log WHERE admin_user_id = ? "
                + "ORDER BY admin_audit_log_id", String.class, adminId))
                .containsExactly("IP_ADD", "IP_ADD", "SETTING_CHANGE", "IP_DELETE", "SETTING_CHANGE", "IP_DELETE");
        assertThat(jdbcTemplate.queryForList("SELECT audit_detail FROM tb_admin_audit_log WHERE admin_user_id = ? "
                + "AND audit_action = 'IP_ADD'", String.class, adminId)).contains("203.0.**.**");
    }

    @Test
    void add_rejectsInvalidAndDuplicate() {
        assertAddFails("198.51.100", ErrorCode.INVALID_INPUT);
        assertAddFails("0.0.0.0/0", ErrorCode.INVALID_INPUT);
        add("198.51.100.1/24");
        assertAddFails("198.51.100.2/24", ErrorCode.IP_DUPLICATED);
    }

    @Test
    void settingsApi_neitherShowsNorChangesIpRestriction() throws Exception {
        send(get("/api/admin/settings"), MINE, null)
                .andExpect(jsonPath("$.data[?(@.settingKey == 'ADMIN_IP_RESTRICTED')]").isEmpty());
        send(put("/api/admin/settings/ADMIN_IP_RESTRICTED"), MINE, "{\"value\":\"Y\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void nonMaster_isForbidden() throws Exception {
        Long roleId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_admin_role (role_name, role_level) VALUES (?, 2) RETURNING admin_role_id",
                Long.class, marker);
        jdbcTemplate.update("UPDATE tb_user SET admin_role_id = ? WHERE user_id = ?", roleId, adminId);

        send(get(URL), MINE, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("MENU_FORBIDDEN"));
    }

    @Test
    void otpStep_fromOtherIp_isBlocked() throws Exception {
        add(MINE);
        enable(true).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE tb_system_setting SET setting_value = 'Y' "
                + "WHERE setting_key = 'ADMIN_OTP_ENABLED'");
        entityManager.clear();
        Cookie pending = mockMvc.perform(post("/api/auth/login").with(csrf()).with(r -> {
                    r.setRemoteAddr(MINE);
                    return r;
                }).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"AdminPass1!\"}".formatted(email)))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("OTP_PENDING");

        for (String path : new String[] {"/setup", "/setup/confirm", "/verify", "/recovery"}) {
            send(post("/api/auth/otp" + path).cookie(pending), OTHER,
                    "{\"code\":\"123456\",\"recoveryCode\":\"ABCD-EFGH\"}")
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("IP_NOT_ALLOWED"));
        }
    }
}
