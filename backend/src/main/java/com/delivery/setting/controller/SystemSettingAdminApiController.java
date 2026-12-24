package com.delivery.setting.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.response.ApiResponse;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.setting.vo.SystemSettingChangeRequestVo;
import com.delivery.setting.vo.SystemSettingResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 운영자 시스템 설정 API. */
@RequireMenu(AdminMenu.SETTING)
@RestController
@RequestMapping("/api/admin/settings")
@RequiredArgsConstructor
public class SystemSettingAdminApiController {

    private final SystemSettingService systemSettingService;

    @GetMapping
    public ApiResponse<List<SystemSettingResponseVo>> list() {
        return ApiResponse.success(systemSettingService.list());
    }

    @PutMapping("/{key}")
    public ApiResponse<SystemSettingResponseVo> change(@PathVariable String key,
            @Valid @RequestBody SystemSettingChangeRequestVo request, @AuthenticationPrincipal AuthUser admin) {
        return ApiResponse.success(
                systemSettingService.change(SystemSettingKey.from(key), request.value(), admin.userId()));
    }
}
