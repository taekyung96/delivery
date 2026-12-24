package com.delivery.audit.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.audit.vo.AdminAuditCountsVo;
import com.delivery.audit.vo.AdminAuditItemResponseVo;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** 운영자 작업 기록 API. 조회 전용. */
@RequireMenu(AdminMenu.AUDIT)
@RestController
@RequestMapping("/api/admin/audits")
@RequiredArgsConstructor
public class AdminAuditApiController {

    private final AdminAuditService adminAuditService;

    @GetMapping
    public ApiResponse<PageResponseVo<AdminAuditItemResponseVo, AdminAuditCountsVo>> list(
            @RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(adminAuditService.list(me.scope(), type, q, from, to, page));
    }
}
