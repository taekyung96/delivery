package com.delivery.adminrole.controller;

import com.delivery.adminrole.security.AnyAdmin;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminMyMenuResponseVo;
import com.delivery.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 운영자 자신의 정보. */
@AnyAdmin
@RestController
@RequestMapping("/api/admin/me")
@RequiredArgsConstructor
public class AdminMeApiController {

    private final AdminRoleService adminRoleService;

    @GetMapping("/menus")
    public ApiResponse<AdminMyMenuResponseVo> menus(@RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me) {
        return ApiResponse.success(adminRoleService.myMenus(me));
    }
}
