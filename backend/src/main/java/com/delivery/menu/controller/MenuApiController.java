package com.delivery.menu.controller;

import com.delivery.global.response.ApiResponse;
import com.delivery.menu.service.MenuCategoryService;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuBoardResponseVo;
import com.delivery.store.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 손님 메뉴 조회 API. 로그인하지 않아도 볼 수 있다.
 */
@RestController
@RequestMapping("/api/stores/{storeId}/menus")
@RequiredArgsConstructor
public class MenuApiController {

    private final StoreService storeService;
    private final MenuService menuService;
    private final MenuCategoryService menuCategoryService;

    @GetMapping
    public ApiResponse<MenuBoardResponseVo> getMenus(@PathVariable Long storeId) {
        storeService.requireCustomerStore(storeId);
        return ApiResponse.success(new MenuBoardResponseVo(menuCategoryService.findCategoriesByStore(storeId),
                menuService.findCustomerMenus(storeId)));
    }
}
