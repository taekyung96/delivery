package com.delivery.sales.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.sales.service.SalesService;
import com.delivery.sales.vo.SalesHomeResponseVo;
import com.delivery.sales.vo.SalesReportResponseVo;
import com.delivery.sales.vo.SalesSettlementResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 사장님 매출·정산 조회 API. 로그인한 사장님 가게만 다룬다.
 */
@RestController
@RequestMapping("/api/owner")
@RequiredArgsConstructor
public class SalesOwnerApiController {

    private final SalesService salesService;

    @GetMapping("/sales/home")
    public ApiResponse<SalesHomeResponseVo> getHome(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(salesService.findHome(owner.userId()));
    }

    /** from·to를 모두 생략하면 오늘까지의 최근 7일. */
    @GetMapping("/sales")
    public ApiResponse<SalesReportResponseVo> getReport(@AuthenticationPrincipal AuthUser owner,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.success(salesService.findReport(owner.userId(), from, to));
    }

    /** 매출 현황 엑셀. 조건은 /sales와 같다. */
    @GetMapping("/sales/file")
    public ResponseEntity<byte[]> downloadReport(@AuthenticationPrincipal AuthUser owner,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return FileDownload.excel("매출현황.xlsx", salesService.downloadReport(owner.userId(), from, to));
    }

    @GetMapping("/settlements/file")
    public ResponseEntity<byte[]> downloadSettlements(@AuthenticationPrincipal AuthUser owner) {
        return FileDownload.excel("정산내역.xlsx", salesService.downloadSettlements(owner.userId()));
    }

    @GetMapping("/settlements")
    public ApiResponse<SalesSettlementResponseVo> getSettlements(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(salesService.findSettlements(owner.userId()));
    }
}
