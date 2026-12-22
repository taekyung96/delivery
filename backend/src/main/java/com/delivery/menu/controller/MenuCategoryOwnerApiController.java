package com.delivery.menu.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.menu.service.MenuCategoryService;
import com.delivery.menu.vo.MenuCategoryOrderRequestVo;
import com.delivery.menu.vo.MenuCategoryResponseVo;
import com.delivery.menu.vo.MenuCategorySaveRequestVo;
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

import java.util.List;

/**
 * 사장님 메뉴 카테고리 API.
 */
@RestController
@RequestMapping("/api/owner/menu-categories")
@RequiredArgsConstructor
public class MenuCategoryOwnerApiController {

    private final MenuCategoryService menuCategoryService;

    @GetMapping
    public ApiResponse<List<MenuCategoryResponseVo>> getMyCategories(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(menuCategoryService.findMyCategories(owner.userId()));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<MenuCategoryResponseVo> createCategory(@AuthenticationPrincipal AuthUser owner,
            @Valid @RequestBody MenuCategorySaveRequestVo request) {
        return ApiResponse.success(
                menuCategoryService.createCategory(owner.userId(), request.menuCategoryName()));
    }

    @PutMapping("/order")
    public ApiResponse<List<MenuCategoryResponseVo>> reorderCategories(@AuthenticationPrincipal AuthUser owner,
            @Valid @RequestBody MenuCategoryOrderRequestVo request) {
        return ApiResponse.success(
                menuCategoryService.reorderCategories(owner.userId(), request.menuCategoryIds()));
    }

    @PutMapping("/{menuCategoryId}")
    public ApiResponse<MenuCategoryResponseVo> renameCategory(@AuthenticationPrincipal AuthUser owner,
            @PathVariable Long menuCategoryId, @Valid @RequestBody MenuCategorySaveRequestVo request) {
        return ApiResponse.success(menuCategoryService.renameCategory(owner.userId(), menuCategoryId,
                request.menuCategoryName()));
    }

    @DeleteMapping("/{menuCategoryId}")
    public ApiResponse<Void> deleteCategory(@AuthenticationPrincipal AuthUser owner,
            @PathVariable Long menuCategoryId) {
        menuCategoryService.deleteCategory(owner.userId(), menuCategoryId);
        return ApiResponse.success(null);
    }
}
