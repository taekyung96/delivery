package com.delivery.mail.controller;

import java.util.Optional;
import java.util.EnumSet;
import org.junit.jupiter.api.BeforeEach;
import com.delivery.support.WithAdmin;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.oauth.CookieOAuth2AuthorizationRequestRepository;
import com.delivery.auth.oauth.OAuth2LoginFailureHandler;
import com.delivery.auth.oauth.OAuth2LoginSuccessHandler;
import com.delivery.global.config.SecurityConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.idempotency.IdempotencyKeyStore;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.mail.service.MailAdminService;
import com.delivery.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 메일 관리 API의 권한·요청 검증·충돌 응답을 확인한다.
 */
@WebMvcTest(MailAdminApiController.class)
@Import(SecurityConfig.class)
class MailAdminApiControllerTest {

    private static final String URL = "/api/admin/mail/templates/OWNER_PASSWORD_SETUP";
    private static final String BODY = "{\"subject\":\"a\",\"bodyHtml\":\"<p>a</p>\",\"version\":0}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MailAdminService mailAdminService;

    // SecurityConfig가 JWT 필터를 만들 때 필요하다. 토큰이 없는 요청이라 동작은 쓰이지 않는다
    @MockitoBean
    private JwtProvider jwtProvider;
    @MockitoBean
    private UserService userService;

    // SecurityConfig의 oauth2Login() 설정이 빈 등록 시점에 필요로 하는 의존성들.
    // 이 테스트는 이 테스트에서 동작은 쓰이지 않는다
    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;
    @MockitoBean
    private CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;
    @MockitoBean
    private OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
    @MockitoBean
    private OAuth2LoginFailureHandler oAuth2LoginFailureHandler;

    // 운영자 메뉴 인터셉터가 필요로 한다
    @MockitoBean
    private AdminRoleService adminRoleService;
    @MockitoBean
    private IpAccessService ipAccessService;

    // 웹 슬라이스는 HandlerInterceptor(멱등 키, ADR 0021)도 올린다. @Idempotent API를 부르지 않아 동작은 쓰이지 않는다
    @MockitoBean
    private IdempotencyKeyStore idempotencyKeyStore;

    @BeforeEach
    void master() {
        given(adminRoleService.findAccess(1L)).willReturn(Optional.of(
                new AdminAccess(1L, 1L, "마스터", 1, true, EnumSet.allOf(AdminMenu.class))));
    }

    @Test
    @WithMockUser(roles = "OWNER")
    void owner_isForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/mail/templates")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/mail/histories")).andExpect(status().isForbidden());
    }

    @Test
    @WithAdmin
    void update_missingField_returns400() throws Exception {
        mockMvc.perform(put(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"a\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithAdmin
    void update_conflict_returns409() throws Exception {
        given(mailAdminService.updateTemplate(any(), any()))
                .willThrow(new BusinessException(ErrorCode.MAIL_TEMPLATE_CHANGED));

        mockMvc.perform(put(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("MAIL_TEMPLATE_CHANGED"));
    }
}
