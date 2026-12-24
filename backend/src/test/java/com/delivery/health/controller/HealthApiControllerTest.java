package com.delivery.health.controller;

import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.oauth.CookieOAuth2AuthorizationRequestRepository;
import com.delivery.auth.oauth.OAuth2LoginFailureHandler;
import com.delivery.auth.oauth.OAuth2LoginSuccessHandler;
import com.delivery.global.config.SecurityConfig;
import com.delivery.user.service.UserService;
import org.junit.jupiter.api.Test;
import com.delivery.global.idempotency.IdempotencyKeyStore;
import com.delivery.ipaccess.service.IpAccessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * /api/health가 인증 없이도(permitAll) 200으로 응답하는지 확인한다.
 */
@WebMvcTest(HealthApiController.class)
@Import(SecurityConfig.class)
class HealthApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // SecurityConfig가 JWT 필터를 만들 때 필요하다. 토큰이 없는 요청이라 동작은 쓰이지 않는다
    @MockitoBean
    private JwtProvider jwtProvider;
    @MockitoBean
    private UserService userService;

    // SecurityConfig의 oauth2Login() 설정이 빈 등록 시점에 필요로 하는 의존성들.
    // 이 테스트는 /api/health만 확인하므로 동작은 쓰이지 않는다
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

    // 웹 슬라이스는 HandlerInterceptor(멱등 키, ADR 0021)도 올린다. /api/health에는 @Idempotent가 없어 동작은 쓰이지 않는다
    @MockitoBean
    private IdempotencyKeyStore idempotencyKeyStore;

    @Test
    void health_permitAll_returns200() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("ok"));
    }
}
