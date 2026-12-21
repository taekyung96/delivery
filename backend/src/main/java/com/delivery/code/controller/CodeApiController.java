package com.delivery.code.controller;

import com.delivery.code.service.CodeService;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 표시용 코드 조회 API (ADR 0005). 비로그인 조회 허용.
 */
@RestController
@RequestMapping("/api/codes")
@RequiredArgsConstructor
public class CodeApiController {

    private final CodeService codeService;

    @GetMapping("/{groupCode}")
    public ApiResponse<List<CodeResponseVo>> getCodes(@PathVariable String groupCode) {
        return ApiResponse.success(codeService.findCodes(groupCode));
    }
}
