package com.delivery.store.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import com.delivery.menu.service.MenuService;
import com.delivery.order.service.OrderAdminService;
import com.delivery.store.service.StoreAdminService;
import com.delivery.store.vo.StoreAdminCountsVo;
import com.delivery.store.vo.StoreAdminDetailResponseVo;
import com.delivery.store.vo.StoreAdminInfoVo;
import com.delivery.store.vo.StoreAdminListItemResponseVo;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserSummaryVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 운영자 가게 조회 API. 조회 전용. 상세는 가게·사장님·메뉴·주문 Service의 결과를 합친다.
 */
@RequireMenu(AdminMenu.STORE)
@RestController
@RequestMapping("/api/admin/stores")
@RequiredArgsConstructor
public class StoreAdminApiController {

    private static final int RECENT_ORDER_LIMIT = 5;

    private final StoreAdminService storeAdminService;
    private final UserService userService;
    private final MenuService menuService;
    private final OrderAdminService orderAdminService;

    @GetMapping
    public ApiResponse<PageResponseVo<StoreAdminListItemResponseVo, StoreAdminCountsVo>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(storeAdminService.listStores(status, q, page));
    }

    @GetMapping("/{storeId}")
    public ApiResponse<StoreAdminDetailResponseVo> get(@PathVariable Long storeId) {
        StoreAdminInfoVo info = storeAdminService.getStore(storeId);
        return ApiResponse.success(new StoreAdminDetailResponseVo(info.store(), info.ownerUserId(),
                userService.findSummary(info.ownerUserId()).map(UserSummaryVo::userName).orElse(null),
                info.createdAt(), menuService.findMenusByStore(storeId),
                orderAdminService.findRecentOrders(storeId, RECENT_ORDER_LIMIT)));
    }
}
