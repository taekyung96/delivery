package com.delivery.auth;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 2차 인증 설정 켜기·끄기(T3). 설정 값 변경은 테스트 트랜잭션과 함께 롤백돼 로컬 DB에는 남지 않는다.
 */
@Tag(TestTags.INTEGRATION)
class AdminOtpSettingIntegrationTest extends AdminQueryIntegrationSupport {

    private static final String URL = "/api/admin/settings/ADMIN_OTP_ENABLED";

    private String email;
    private Long adminId;

    @Autowired
    private EncryptConverter encryptConverter;

    private Cookie newAdmin() {
        email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        adminId = userService.findCredentialByEmail(email).orElseThrow().userId();
        return cookie(adminId, UserRole.ADMIN);
    }

    private org.springframework.test.web.servlet.ResultActions change(Cookie access, String value) throws Exception {
        return mockMvc.perform(put(URL).with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"" + value + "\"}"));
    }

    @Test
    void turnOn_requiresOwnAuthenticator_turnOffDoesNot() throws Exception {
        Cookie access = newAdmin();
        jdbcTemplate.update("UPDATE tb_system_setting SET setting_value = 'N' "
                + "WHERE setting_key = 'ADMIN_OTP_ENABLED'");

        change(access, "Y").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OTP_NOT_REGISTERED"));
        change(access, "maybe").andExpect(status().isBadRequest());

        jdbcTemplate.update("INSERT INTO tb_user_otp (user_id, otp_secret_enc, registered_at, created_at, updated_at) "
                + "VALUES (?, ?, now(), now(), now())", adminId, encryptConverter.convertToDatabaseColumn("TESTSECRET"));
        change(access, "Y").andExpect(status().isOk()).andExpect(jsonPath("$.data.settingValue").value("Y"));

        // 켠 뒤 비밀번호만으로는 로그인되지 않는다 — 설정을 DB에서 바로 읽는다
        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"AdminPass1!\"}".formatted(email)))
                .andExpect(jsonPath("$.data.otpStep").value("CODE"));

        change(access, "N").andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_admin_audit_log WHERE admin_user_id = ? "
                + "AND audit_action = 'SETTING_CHANGE'", Long.class, adminId)).isEqualTo(2);
    }
}
