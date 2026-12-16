package com.delivery.auth;

import com.delivery.support.TestTags;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 간편 로그인(카카오·네이버·구글) 인가 요청·콜백 실패 흐름을 실제 Security 설정으로 확인한다 (ADR 0018).
 * 세션을 만들지 않는지(JSESSIONID 없음)도 함께 확인한다 — 다중 WAS 대비 (ADR 0007).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class OAuth2LoginAcceptanceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    // AuthFlowIntegrationTest의 csrfEndpoint_setsXsrfCookie와 같은 이유로 새 스프링 컨텍스트가 필요하다 —
    // 다른 테스트가 .with(csrf())로 MockMvc 보안 테스트 지원을 쓰면 공유 컨텍스트의 CsrfFilter 상태가
    // 영향을 받아 이 요청에서도 세션이 만들어질 수 있다
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    void authorizationRequest_redirectsToKakao_setsAuthRequestCookie_createsNoSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/kakao"))
                .andExpect(status().isFound())
                .andReturn();

        String location = result.getResponse().getHeader("Location");
        assertThat(location).startsWith("https://kauth.kakao.com/oauth/authorize?");
        assertThat(location).contains("client_id=af69c9a15240b9a63fa2c46856b2d0d5");
        assertThat(location).contains("state=");
        assertThat(location).contains("redirect_uri=");
        assertThat(result.getResponse().getCookie("OAUTH2_AUTH_REQUEST")).isNotNull();
        assertThat(result.getResponse().getCookie("JSESSIONID")).isNull();
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "naver, https://nid.naver.com/oauth2.0/authorize?, client_id=_6ojV0TVWsuBKkIhQxBF",
            "google, https://accounts.google.com/o/oauth2/v2/auth?, client_id=1059668781244-cmaej2t99p0jqfk3a6k04j0d5hln1anq.apps.googleusercontent.com"
    })
    void authorizationRequest_redirectsToNaverAndGoogle(String registrationId, String authorizeUrl, String clientIdParam)
            throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/" + registrationId))
                .andExpect(status().isFound())
                .andReturn();

        String location = result.getResponse().getHeader("Location");
        assertThat(location).startsWith(authorizeUrl).contains(clientIdParam).contains("state=");
        assertThat(result.getResponse().getCookie("OAUTH2_AUTH_REQUEST")).isNotNull();
    }

    @Test
    void callback_withErrorParam_andNoAuthCookie_redirectsToLoginError() throws Exception {
        mockMvc.perform(get("/login/oauth2/code/kakao").param("error", "access_denied").param("state", "x"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/login?error=social"));
    }
}
