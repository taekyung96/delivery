package com.delivery.adminrole.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminRoleListResponseVo;
import com.delivery.adminrole.vo.AdminRoleSaveRequestVo;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 운영자 권한 API. */
@RequireMenu(AdminMenu.STAFF)
@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
public class AdminRoleApiController {

    private final AdminRoleService adminRoleService;

    @GetMapping
    public ApiResponse<AdminRoleListResponseVo> list(@RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me) {
        return ApiResponse.success(adminRoleService.listRoles(me));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<Long> create(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody AdminRoleSaveRequestVo request) {
        return ApiResponse.success(adminRoleService.createRole(admin.userId(), request));
    }

    @PutMapping("/{roleId}")
    public ApiResponse<Void> update(@AuthenticationPrincipal AuthUser admin, @PathVariable Long roleId,
            @Valid @RequestBody AdminRoleSaveRequestVo request) {
        adminRoleService.updateRole(admin.userId(), roleId, request);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{roleId}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthUser admin, @PathVariable Long roleId) {
        adminRoleService.deleteRole(admin.userId(), roleId);
        return ApiResponse.success(null);
    }
}
