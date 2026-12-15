package com.delivery.member.controller;

import com.delivery.global.response.ApiResponse;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 운영자의 회원 관리 API. 사장님 계정은 회원가입이 아니라 운영자가 등록한다 (ADR 0016).
 */
@RestController
@RequestMapping("/api/admin/owners")
@RequiredArgsConstructor
public class MemberAdminApiController {

    private final MemberService memberService;

    @PostMapping
    public ApiResponse<OwnerRegisterResponseVo> registerOwner(@Valid @RequestBody OwnerRegisterRequestVo request) {
        return ApiResponse.success(memberService.registerOwner(request));
    }
}
