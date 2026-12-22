package com.delivery.auth.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.LoginHistoryCountsVo;
import com.delivery.auth.vo.LoginHistoryItemResponseVo;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 운영자 로그인 이력 API. 조회 전용.
 */
@RequireMenu(AdminMenu.LOGIN_HISTORY)
@RestController
@RequestMapping("/api/admin/logins")
@RequiredArgsConstructor
public class LoginHistoryAdminApiController {

    private final LoginHistoryService loginHistoryService;

    @GetMapping
    public ApiResponse<PageResponseVo<LoginHistoryItemResponseVo, LoginHistoryCountsVo>> list(
            @RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer days,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(loginHistoryService.listForAdmin(me.scope(), result, q, days, page));
    }
}
