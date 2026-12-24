package com.delivery.order.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import com.delivery.order.service.OrderAdminService;
import com.delivery.order.vo.OrderAdminCountsVo;
import com.delivery.order.vo.OrderAdminDetailResponseVo;
import com.delivery.order.vo.OrderAdminListItemResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
            @RequestParam(required = false) Integer days,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(orderAdminService.listOrders(status, q, days, page));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderAdminDetailResponseVo> get(@PathVariable Long orderId) {
        return ApiResponse.success(orderAdminService.getOrder(orderId));
    }
}
