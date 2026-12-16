package com.delivery.health.controller;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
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

    @Test
    void health_permitAll_returns200() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("ok"));
    }
}
