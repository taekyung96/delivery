package com.delivery.code.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.code.service.CodeAdminService;
import com.delivery.code.vo.CodeCreateRequestVo;
import com.delivery.code.vo.CodeGroupResponseVo;
import com.delivery.code.vo.CodeOrderRequestVo;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.code.vo.CodeUpdateRequestVo;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 운영자 공통 코드 관리 API. 항목 조회는 `/api/codes/{groupCode}`를 쓴다. */
@RequireMenu(AdminMenu.CODE)
@RestController
@RequestMapping("/api/admin/codes")
@RequiredArgsConstructor
public class CodeAdminApiController {

    private final CodeAdminService codeAdminService;

    @GetMapping
    public ApiResponse<List<CodeGroupResponseVo>> getGroups() {
        return ApiResponse.success(codeAdminService.findGroups());
    }

    @Idempotent
    @PostMapping("/{groupCode}")
    public ApiResponse<CodeResponseVo> createCode(@PathVariable String groupCode,
            @Valid @RequestBody CodeCreateRequestVo request) {
        return ApiResponse.success(codeAdminService.createCode(groupCode, request));
    }

    @PatchMapping("/{groupCode}/{code}")
    public ApiResponse<CodeResponseVo> updateCode(@PathVariable String groupCode, @PathVariable String code,
            @Valid @RequestBody CodeUpdateRequestVo request) {
        return ApiResponse.success(codeAdminService.updateCode(groupCode, code, request));
    }

    @PutMapping("/{groupCode}/order")
    public ApiResponse<List<CodeResponseVo>> reorderCodes(@PathVariable String groupCode,
            @Valid @RequestBody CodeOrderRequestVo request) {
        return ApiResponse.success(codeAdminService.reorderCodes(groupCode, request.codes()));
    }
}
