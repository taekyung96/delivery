package com.delivery.adminrole.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.service.AdminStaffService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminStaffRegisterRequestVo;
import com.delivery.adminrole.vo.AdminStaffResponseVo;
import com.delivery.adminrole.vo.AdminStaffRoleRequestVo;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.service.PasswordSetupMailer;
import com.delivery.auth.vo.PasswordSetupLinkResponseVo;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerStatusCountsVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 운영자 계정 API. 서비스의 트랜잭션이 끝난 뒤 메일을 보내고 세션을 끊는다. */
@RequireMenu(AdminMenu.STAFF)
@RestController
@RequestMapping("/api/admin/staff")
@RequiredArgsConstructor
public class AdminStaffApiController {

    private final AdminStaffService adminStaffService;
    private final PasswordSetupMailer passwordSetupMailer;
    private final AuthService authService;

    @GetMapping
    public ApiResponse<PageResponseVo<AdminStaffResponseVo, OwnerStatusCountsVo>> list(
            @RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long roleId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(adminStaffService.list(me, status, roleId, q, page));
    }

    @GetMapping("/{userId}")
    public ApiResponse<AdminStaffResponseVo> get(@RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @PathVariable Long userId) {
        return ApiResponse.success(adminStaffService.get(me, userId));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<PasswordSetupLinkResponseVo> register(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody AdminStaffRegisterRequestVo request) {
        return send(adminStaffService.register(admin.userId(), request));
    }

    @Idempotent
    @PostMapping("/{userId}/password-setup-link")
    public ApiResponse<PasswordSetupLinkResponseVo> reissuePasswordSetupLink(
            @AuthenticationPrincipal AuthUser admin, @PathVariable Long userId) {
        return send(adminStaffService.prepareSetupLink(admin.userId(), userId));
    }

    @PutMapping("/{userId}/role")
    public ApiResponse<Void> changeRole(@AuthenticationPrincipal AuthUser admin, @PathVariable Long userId,
            @Valid @RequestBody AdminStaffRoleRequestVo request) {
        adminStaffService.changeRole(admin.userId(), userId, request.roleId());
        return ApiResponse.success(null);
    }

    @PostMapping("/{userId}/suspend")
    public ApiResponse<Void> suspend(@AuthenticationPrincipal AuthUser admin, @PathVariable Long userId) {
        adminStaffService.suspend(admin.userId(), userId);
        authService.revokeAllTokens(userId);
        return ApiResponse.success(null);
    }

    @PostMapping("/{userId}/activate")
    public ApiResponse<Void> activate(@AuthenticationPrincipal AuthUser admin, @PathVariable Long userId) {
        adminStaffService.activate(admin.userId(), userId);
        return ApiResponse.success(null);
    }

    private ApiResponse<PasswordSetupLinkResponseVo> send(OwnerContactVo contact) {
        return ApiResponse.success(passwordSetupMailer.send(contact.userId(), contact.userName(), contact.userEmail(),
                UserRole.ADMIN));
    }
}
