package com.delivery.ipaccess.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.ipaccess.vo.IpAccessCreateRequestVo;
import com.delivery.ipaccess.vo.IpAccessEnableRequestVo;
import com.delivery.ipaccess.vo.IpAccessResponseVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 운영자 접속 IP 관리 API. 마스터 전용. */
@RequireMenu(value = AdminMenu.IP_ACCESS, masterOnly = true)
@RestController
@RequestMapping("/api/admin/ip-access")
@RequiredArgsConstructor
public class IpAccessAdminApiController {

    private final IpAccessService ipAccessService;

    @GetMapping
    public ApiResponse<IpAccessResponseVo> get(HttpServletRequest request) {
        return ApiResponse.success(ipAccessService.get(clientIp(request)));
    }

    @Idempotent
    @PostMapping("/ips")
    public ApiResponse<Void> add(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody IpAccessCreateRequestVo body) {
        ipAccessService.add(admin.userId(), body);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/ips/{allowedIpId}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthUser admin, @PathVariable Long allowedIpId,
            HttpServletRequest request) {
        ipAccessService.delete(admin.userId(), allowedIpId, clientIp(request));
        return ApiResponse.success(null);
    }

    @PutMapping("/enabled")
    public ApiResponse<Void> changeEnabled(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody IpAccessEnableRequestVo body, HttpServletRequest request) {
        ipAccessService.changeEnabled(admin.userId(), body.enabled(), clientIp(request));
        return ApiResponse.success(null);
    }

    private static String clientIp(HttpServletRequest request) {
        return LoginClientInfo.from(request).clientIp();
    }
}
