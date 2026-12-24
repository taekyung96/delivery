package com.delivery.auth.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.service.AdminOtpService;
import com.delivery.auth.vo.AdminOtpStatusResponseVo;
import com.delivery.auth.vo.AuthOtpCodeRequestVo;
import com.delivery.auth.vo.AuthOtpConfirmResponseVo;
import com.delivery.auth.vo.AuthOtpSetupResponseVo;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 설정 화면에서 쓰는 내 인증 앱 연결 API. 연결이 없을 때만 연결할 수 있다 (T10). */
@RequireMenu(AdminMenu.SETTING)
@RestController
@RequestMapping("/api/admin/otp")
@RequiredArgsConstructor
public class AdminOtpApiController {

    private final AdminOtpService adminOtpService;

    @GetMapping
    public ApiResponse<AdminOtpStatusResponseVo> status(@AuthenticationPrincipal AuthUser admin) {
        return ApiResponse.success(new AdminOtpStatusResponseVo(adminOtpService.isRegistered(admin.userId())));
    }

    @PostMapping("/setup")
    public ApiResponse<AuthOtpSetupResponseVo> setup(@AuthenticationPrincipal AuthUser admin,
                                                     HttpServletRequest request) {
        return ApiResponse.success(adminOtpService.setupLoggedIn(admin.userId(), LoginClientInfo.from(request)));
    }

    @PostMapping("/confirm")
    public ApiResponse<AuthOtpConfirmResponseVo> confirm(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody AuthOtpCodeRequestVo body, HttpServletRequest request) {
        return ApiResponse.success(new AuthOtpConfirmResponseVo(
                adminOtpService.confirmLoggedIn(admin.userId(), body.code(), LoginClientInfo.from(request))
                        .recoveryCodes(), null));
    }
}
