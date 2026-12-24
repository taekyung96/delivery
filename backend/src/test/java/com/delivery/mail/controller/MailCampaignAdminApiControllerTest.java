package com.delivery.mail.controller;

import static org.mockito.BDDMockito.given;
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
import com.delivery.global.idempotency.IdempotencyKeyStore;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.mail.service.MailCampaignService;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 메일 캠페인 API의 권한·요청 검증을 확인한다.
 */
@WebMvcTest(MailCampaignAdminApiController.class)
@Import(SecurityConfig.class)
class MailCampaignAdminApiControllerTest {

    private static final String URL = "/api/admin/mail/campaigns";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MailCampaignService mailCampaignService;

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
        mockMvc.perform(get(URL)).andExpect(status().isForbidden());
        mockMvc.perform(get(URL + "/1/recipients/excluded-file")).andExpect(status().isForbidden());
    }

    @Test
    @WithAdmin
    void missingFields_return400() throws Exception {
        mockMvc.perform(put(URL + "/1").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"campaignName\":\"a\"}"))
                .andExpect(status().isBadRequest());
    }
}
