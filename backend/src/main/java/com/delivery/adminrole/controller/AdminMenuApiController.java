package com.delivery.adminrole.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.vo.AdminMenuGroupRenameRequestVo;
import com.delivery.adminrole.vo.AdminMenuGroupResponseVo;
import com.delivery.adminrole.vo.AdminMenuOrderRequestVo;
import com.delivery.adminrole.vo.AdminMenuUpdateRequestVo;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 왼쪽 메뉴 관리 API. 마스터 전용. */
@RequireMenu(value = AdminMenu.STAFF, masterOnly = true)
@RestController
@RequestMapping("/api/admin/menus")
@RequiredArgsConstructor
public class AdminMenuApiController {

    private final AdminRoleService adminRoleService;

    @GetMapping
    public ApiResponse<List<AdminMenuGroupResponseVo>> list() {
        return ApiResponse.success(adminRoleService.listMenus());
    }

    @PutMapping("/order")
    public ApiResponse<Void> reorder(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody AdminMenuOrderRequestVo request) {
        adminRoleService.reorderMenus(admin.userId(), request);
        return ApiResponse.success(null);
    }

    @PatchMapping("/groups/{groupCode}")
    public ApiResponse<Void> renameGroup(@AuthenticationPrincipal AuthUser admin, @PathVariable String groupCode,
            @Valid @RequestBody AdminMenuGroupRenameRequestVo request) {
        adminRoleService.renameGroup(admin.userId(), groupCode, request.groupName());
        return ApiResponse.success(null);
    }

    @PatchMapping("/{menuCode}")
    public ApiResponse<Void> update(@AuthenticationPrincipal AuthUser admin, @PathVariable AdminMenu menuCode,
            @Valid @RequestBody AdminMenuUpdateRequestVo request) {
        adminRoleService.updateMenu(admin.userId(), menuCode, request);
        return ApiResponse.success(null);
    }
}
