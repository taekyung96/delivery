package com.delivery.user.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.service.AuthService;
import com.delivery.global.response.ApiResponse;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * 운영자의 회원 관리 API. 사장님 계정은 회원가입이 아니라 운영자가 등록한다 (ADR 0016).
 * 사장님 계정 정지·정지 해제(A1)도 여기서 다룬다 — 두 도메인(user·auth)을 엮는 orchestrate 호출이라
 * 컨트롤러에서 두 Service를 함께 부른다(각자 자기 트랜잭션에서 실행).
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class UserAdminApiController {

    private final UserService userService;
    private final AuthService authService;
    private final Clock clock;

    @PostMapping("/owners")
    public ApiResponse<OwnerRegisterResponseVo> registerOwner(@Valid @RequestBody OwnerRegisterRequestVo request) {
        return ApiResponse.success(userService.registerOwner(request));
    }

    /** 사장님 계정을 정지한다. 즉시 로그인·기존 세션을 모두 끊는다 (A1·A2). */
    @PostMapping("/users/{userId}/suspend")
    public ApiResponse<Void> suspend(@PathVariable Long userId, @AuthenticationPrincipal AuthUser admin) {
        userService.suspend(admin.userId(), userId, OffsetDateTime.now(clock));
        authService.revokeAllTokens(userId);
        return ApiResponse.success(null);
    }

    /** 사장님 계정 정지를 해제한다. */
    @PostMapping("/users/{userId}/activate")
    public ApiResponse<Void> activate(@PathVariable Long userId) {
        userService.activate(userId);
        return ApiResponse.success(null);
    }
}
