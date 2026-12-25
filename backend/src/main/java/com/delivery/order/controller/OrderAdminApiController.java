package com.delivery.order.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.global.response.PageResponseVo;
import com.delivery.order.service.OrderAdminService;
import com.delivery.order.vo.OrderAdminCountsVo;
import com.delivery.order.vo.OrderAdminDetailResponseVo;
import com.delivery.order.vo.OrderAdminListItemResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 운영자 주문 조회 API. 조회 전용.
 */
@RequireMenu(AdminMenu.ORDER)
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class OrderAdminApiController {

    private final OrderAdminService orderAdminService;

    @GetMapping
    public ApiResponse<PageResponseVo<OrderAdminListItemResponseVo, OrderAdminCountsVo>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(orderAdminService.listOrders(status, q, from, to, page));
    }

    /** 주문 엑셀. 조건은 목록과 같고 모든 쪽을 담는다. */
    @GetMapping("/file")
    public ResponseEntity<byte[]> download(@RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return FileDownload.excel("주문조회.xlsx", orderAdminService.downloadOrders(status, q, from, to));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderAdminDetailResponseVo> get(@PathVariable Long orderId) {
        return ApiResponse.success(orderAdminService.getOrder(orderId));
    }
}
