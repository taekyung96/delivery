package com.delivery.auth.controller;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.adminrole.security.AnyAdmin;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.AuthActivityResponseVo;
import com.delivery.auth.vo.AuthActivityResult;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthLoginResponseVo;
import com.delivery.auth.vo.AuthPasswordChangeRequestVo;
import com.delivery.auth.vo.AuthPasswordSetupInfoResponseVo;
import com.delivery.auth.vo.AuthPasswordSetupRequestVo;
import com.delivery.auth.vo.AuthPasswordSetupResponseVo;
import com.delivery.auth.vo.AuthUserResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.vo.LoginResult;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.ApiResponse;
import com.delivery.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    private final UserService userService;
    private final AuthCookieManager authCookieManager;

    /** CSRF 토큰 쿠키(XSRF-TOKEN)를 내려준다. 화면은 쓰기 요청 전에 쿠키가 없으면 호출한다. */
    @GetMapping("/csrf")
    public ApiResponse<Void> csrf(CsrfToken csrfToken) {
        // 지연 생성되는 토큰을 읽어야 응답에 쿠키가 실린다
        csrfToken.getToken();
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<AuthLoginResponseVo> login(@Valid @RequestBody AuthLoginRequestVo request,
                                                  HttpServletRequest httpRequest, HttpServletResponse response) {
        LoginResult result = authService.login(request, LoginClientInfo.from(httpRequest));
        if (result.otpStep() != null) {
            authCookieManager.addOtpPending(response, result.otpPendingToken());
            return ApiResponse.success(new AuthLoginResponseVo(null, result.otpStep()));
        }
        authCookieManager.addTokens(response, result.tokens());
        return ApiResponse.success(new AuthLoginResponseVo(AuthUserResponseVo.from(result.tokens().user()), null));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthUserResponseVo> refresh(
            @CookieValue(name = AuthCookieManager.REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        AuthTokens tokens = authService.refresh(refreshToken);
        authCookieManager.addTokens(response, tokens);
        return ApiResponse.success(AuthUserResponseVo.from(tokens.user()));
    }

    /** 운영자가 화면을 사용했음을 알린다. Access 쿠키만 새로 내려준다. */
    @AnyAdmin
    @PostMapping("/activity")
    public ApiResponse<AuthActivityResponseVo> activity(@AuthenticationPrincipal AuthUser authUser,
            @CookieValue(name = AuthCookieManager.REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        AuthActivityResult result = authService.recordActivity(authUser.userId(), refreshToken);
        authCookieManager.addAccessToken(response, result.accessToken(), result.accessTokenTtl());
        return ApiResponse.success(new AuthActivityResponseVo(result.idleMinutes()));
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
    public ApiResponse<AuthUserResponseVo> me(@AuthenticationPrincipal AuthUser authUser) {
        // 변경 사유는 DB가 아니라 이 세션(Access 토큰)이 막혀 있는지를 따른다
        return ApiResponse.success(AuthUserResponseVo.from(userService.findSummary(authUser.userId())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED))
                .blockingOnly(authUser.passwordChangeRequired())));
    }

    @PostMapping("/password")
    public ApiResponse<AuthUserResponseVo> changePassword(@AuthenticationPrincipal AuthUser authUser,
                                                           @Valid @RequestBody AuthPasswordChangeRequestVo request,
                                                           HttpServletRequest httpRequest, HttpServletResponse response) {
        AuthTokens tokens = authService.changePassword(authUser.userId(), request.currentPassword(),
                request.newPassword(), LoginClientInfo.from(httpRequest));
        authCookieManager.addTokens(response, tokens);
        return ApiResponse.success(AuthUserResponseVo.from(tokens.user()));
    }

    /** 비밀번호 설정 링크 확인(S6). 모르거나 만료·사용된 링크는 모두 INVALID_SETUP_TOKEN. */
    @GetMapping("/password-setup/{token}")
    public ApiResponse<AuthPasswordSetupInfoResponseVo> passwordSetupInfo(@PathVariable String token) {
        return ApiResponse.success(authService.getPasswordSetupInfo(token));
    }

    /** 비밀번호 설정(S6). 로그인시키지 않고 로그인 화면으로 보낸다. */
    @PostMapping("/password-setup")
    public ApiResponse<AuthPasswordSetupResponseVo> passwordSetup(
            @Valid @RequestBody AuthPasswordSetupRequestVo request) {
        return ApiResponse.success(authService.completePasswordSetup(request.token(), request.newPassword()));
    }
}
