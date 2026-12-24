package com.delivery.auth.controller;

import com.delivery.auth.cookie.AuthCookieManager;
import com.delivery.auth.service.AdminOtpService;
import com.delivery.auth.vo.AuthLoginResponseVo;
import com.delivery.auth.vo.AuthOtpCodeRequestVo;
import com.delivery.auth.vo.AuthOtpConfirmResponseVo;
import com.delivery.auth.vo.AuthOtpConfirmResult;
import com.delivery.auth.vo.AuthOtpRecoveryRequestVo;
import com.delivery.auth.vo.AuthOtpSetupResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.AuthUserResponseVo;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.vo.OtpStep;
import com.delivery.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 비밀번호를 통과한 뒤의 2차 인증 API. 임시 토큰 쿠키(OTP_PENDING)로만 쓴다. */
@RestController
@RequestMapping("/api/auth/otp")
@RequiredArgsConstructor
public class AuthOtpApiController {

    private final AdminOtpService adminOtpService;
    private final AuthCookieManager authCookieManager;

    @PostMapping("/verify")
    public ApiResponse<AuthLoginResponseVo> verify(
            @CookieValue(name = AuthCookieManager.OTP_PENDING, required = false) String pendingToken,
            @Valid @RequestBody AuthOtpCodeRequestVo request,
            HttpServletRequest httpRequest, HttpServletResponse response) {
        AuthTokens tokens = adminOtpService.verify(pendingToken, request.code(), LoginClientInfo.from(httpRequest));
        return ApiResponse.success(new AuthLoginResponseVo(completeLogin(response, tokens), null));
    }

    @PostMapping("/recovery")
    public ApiResponse<AuthLoginResponseVo> recovery(
            @CookieValue(name = AuthCookieManager.OTP_PENDING, required = false) String pendingToken,
            @Valid @RequestBody AuthOtpRecoveryRequestVo request,
            HttpServletRequest httpRequest, HttpServletResponse response) {
        authCookieManager.addOtpPending(response, adminOtpService.recover(pendingToken, request.recoveryCode(),
                LoginClientInfo.from(httpRequest)));
        return ApiResponse.success(new AuthLoginResponseVo(null, OtpStep.SETUP));
    }

    @PostMapping("/setup")
    public ApiResponse<AuthOtpSetupResponseVo> setup(
            @CookieValue(name = AuthCookieManager.OTP_PENDING, required = false) String pendingToken,
            HttpServletRequest httpRequest) {
        return ApiResponse.success(adminOtpService.setup(pendingToken, LoginClientInfo.from(httpRequest)));
    }

    @PostMapping("/setup/confirm")
    public ApiResponse<AuthOtpConfirmResponseVo> confirm(
            @CookieValue(name = AuthCookieManager.OTP_PENDING, required = false) String pendingToken,
            @Valid @RequestBody AuthOtpCodeRequestVo request,
            HttpServletRequest httpRequest, HttpServletResponse response) {
        AuthOtpConfirmResult result = adminOtpService.confirmSetup(pendingToken, request.code(),
                LoginClientInfo.from(httpRequest));
        return ApiResponse.success(
                new AuthOtpConfirmResponseVo(result.recoveryCodes(), completeLogin(response, result.tokens())));
    }

    /** 로그인 쿠키를 내려주고 임시 토큰 쿠키를 지운다. */
    private AuthUserResponseVo completeLogin(HttpServletResponse response, AuthTokens tokens) {
        authCookieManager.addTokens(response, tokens);
        authCookieManager.clearOtpPending(response);
        return AuthUserResponseVo.from(tokens.user());
    }
}
