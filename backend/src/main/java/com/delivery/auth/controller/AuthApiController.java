package com.delivery.auth.controller;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.jwt.AuthMember;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthMemberResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.ApiResponse;
import com.delivery.member.service.MemberService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 이메일 로그인·토큰 재발급·로그아웃·내 정보 API. 토큰은 쿠키로만 내려준다.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthApiController {

    private final AuthService authService;
    private final MemberService memberService;
    private final AuthCookieManager authCookieManager;

    /** CSRF 토큰 쿠키(XSRF-TOKEN)를 내려준다. 화면은 쓰기 요청 전에 쿠키가 없으면 호출한다. */
    @GetMapping("/csrf")
    public ApiResponse<Void> csrf(CsrfToken csrfToken) {
        // 지연 생성되는 토큰을 읽어야 응답에 쿠키가 실린다
        csrfToken.getToken();
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<AuthMemberResponseVo> login(@Valid @RequestBody AuthLoginRequestVo request,
                                                   HttpServletResponse response) {
        AuthTokens tokens = authService.login(request);
        authCookieManager.addTokens(response, tokens);
        return ApiResponse.success(AuthMemberResponseVo.from(tokens.member()));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthMemberResponseVo> refresh(
            @CookieValue(name = AuthCookieManager.REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        AuthTokens tokens = authService.refresh(refreshToken);
        authCookieManager.addTokens(response, tokens);
        return ApiResponse.success(AuthMemberResponseVo.from(tokens.member()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @CookieValue(name = AuthCookieManager.REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.logout(refreshToken);
        authCookieManager.clear(response);
        return ApiResponse.success(null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthMemberResponseVo> me(@AuthenticationPrincipal AuthMember authMember) {
        return ApiResponse.success(AuthMemberResponseVo.from(memberService.findSummary(authMember.memberId())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED))));
    }
}
