package com.delivery.auth;

import com.delivery.member.service.MemberService;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.support.TestTags;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 로그인 → 내 정보 → 재발급(로테이션·재사용 감지) → 로그아웃, CSRF, 역할별 권한을 실제 DB로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
@Transactional
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemberService memberService;

    private String ownerEmail;

    @BeforeEach
    void setUp() {
        ownerEmail = "owner-" + UUID.randomUUID() + "@test.com";
        memberService.registerOwner(new OwnerRegisterRequestVo(ownerEmail, PASSWORD, "테스트 사장님"));
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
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
    void login_success_setsHttpOnlyCookies() throws Exception {
        MvcResult result = login(ownerEmail, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        Cookie access = cookie(result, "ACCESS_TOKEN");
        Cookie refresh = cookie(result, "REFRESH_TOKEN");
        assertThat(access.isHttpOnly()).isTrue();
        assertThat(access.getPath()).isEqualTo("/");
        assertThat(refresh.isHttpOnly()).isTrue();
        assertThat(refresh.getPath()).isEqualTo("/api/auth");
        assertThat(result.getResponse().getContentAsString()).contains("\"role\":\"OWNER\"");
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        MvcResult result = login(ownerEmail, "wrong-password");

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(result.getResponse().getContentAsString()).contains("LOGIN_FAILED");
    }

    @Test
    void login_unknownEmail_returns401() throws Exception {
        String unknownEmail = "unknown-" + UUID.randomUUID() + "@test.com";

        MvcResult result = login(unknownEmail, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(result.getResponse().getContentAsString()).contains("LOGIN_FAILED");
    }

    @Test
    void login_withoutCsrf_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ownerEmail, PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void me_withAccessCookie_returnsMember_withoutToken_returns401() throws Exception {
        Cookie access = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        mockMvc.perform(get("/api/auth/me").cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("테스트 사장님"))
                .andExpect(jsonPath("$.data.role").value("OWNER"));
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void me_withBearerHeader_returnsMember() throws Exception {
        Cookie access = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + access.getValue()))
                .andExpect(status().isOk());
    }

    @Test
    void refresh_rotates_andReusedOldTokenRevokesAll() throws Exception {
        Cookie first = cookie(login(ownerEmail, PASSWORD), "REFRESH_TOKEN");

        MvcResult rotated = refresh(first);
        assertThat(rotated.getResponse().getStatus()).isEqualTo(200);
        Cookie second = cookie(rotated, "REFRESH_TOKEN");
        assertThat(second.getValue()).isNotEqualTo(first.getValue());

        // 이미 교체된 토큰 재사용 → 거부 + 그 회원의 모든 토큰 폐기
        MvcResult reused = refresh(first);
        assertThat(reused.getResponse().getStatus()).isEqualTo(401);
        assertThat(reused.getResponse().getContentAsString()).contains("INVALID_REFRESH_TOKEN");
        assertThat(refresh(second).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void logout_revokesRefreshToken_andClearsCookies() throws Exception {
        Cookie refreshCookie = cookie(login(ownerEmail, PASSWORD), "REFRESH_TOKEN");

        MvcResult result = mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(refreshCookie)).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookie(result, "ACCESS_TOKEN").getMaxAge()).isZero();
        assertThat(cookie(result, "REFRESH_TOKEN").getMaxAge()).isZero();
        assertThat(refresh(refreshCookie).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void adminRegistersOwner_ownerForbidden_duplicateConflict() throws Exception {
        String adminEmail = "admin-" + UUID.randomUUID() + "@test.com";
        memberService.createAdminIfAbsent(adminEmail, PASSWORD);
        Cookie adminAccess = cookie(login(adminEmail, PASSWORD), "ACCESS_TOKEN");
        Cookie ownerAccess = cookie(login(ownerEmail, PASSWORD), "ACCESS_TOKEN");
        String newOwner = "{\"email\":\"new-%s@test.com\",\"password\":\"password123\",\"nickname\":\"새 사장님\"}"
                .formatted(UUID.randomUUID());

        mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("새 사장님"));
        mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_EMAIL"));
        mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(ownerAccess)
                        .contentType(MediaType.APPLICATION_JSON).content(newOwner))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void csrfEndpoint_setsXsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf")).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookie(result, "XSRF-TOKEN").isHttpOnly()).isFalse();
    }
}
