package com.delivery.menu.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuOptionResponseVo;
import com.delivery.menu.vo.MenuOrderRequestVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.menu.vo.MenuSignatureRequestVo;
import com.delivery.menu.vo.MenuSoldOutRequestVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 사장님 메뉴 관리 API. 로그인한 사장님 가게에 속한 메뉴만 다룬다 — 경로의 menuId는 소유 확인을 거친다 (D6).
 */
@RestController
@RequestMapping("/api/owner/menus")
@RequiredArgsConstructor
public class MenuOwnerApiController {

    private final MenuService menuService;

    @GetMapping
    public ApiResponse<List<MenuItemResponseVo>> getMyMenus(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(menuService.findMyMenus(owner.userId()));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<MenuItemResponseVo> createMenu(@AuthenticationPrincipal AuthUser owner,
                                                        @Valid @RequestBody MenuSaveRequestVo request) {
        return ApiResponse.success(menuService.createMenu(owner.userId(), request));
    }

    @PutMapping("/order")
    public ApiResponse<List<MenuItemResponseVo>> reorderMenus(@AuthenticationPrincipal AuthUser owner,
                                                                @Valid @RequestBody MenuOrderRequestVo request) {
        return ApiResponse.success(menuService.reorderMenus(owner.userId(), request));
    }

    @PutMapping("/{menuId}")
    public ApiResponse<MenuItemResponseVo> updateMenu(@AuthenticationPrincipal AuthUser owner,
                                                        @PathVariable Long menuId,
                                                        @Valid @RequestBody MenuSaveRequestVo request) {
        return ApiResponse.success(menuService.updateMenu(owner.userId(), menuId, request));
    }

    @PatchMapping("/{menuId}/sold-out")
    public ApiResponse<MenuItemResponseVo> changeSoldOut(@AuthenticationPrincipal AuthUser owner,
                                                           @PathVariable Long menuId,
                                                           @Valid @RequestBody MenuSoldOutRequestVo request) {
        return ApiResponse.success(menuService.changeSoldOut(owner.userId(), menuId, request.soldOut()));
    }

    @PatchMapping("/options/{menuOptionId}/sold-out")
    public ApiResponse<MenuOptionResponseVo> changeOptionSoldOut(@AuthenticationPrincipal AuthUser owner,
                                                                   @PathVariable Long menuOptionId,
                                                                   @Valid @RequestBody MenuSoldOutRequestVo request) {
        return ApiResponse.success(
                menuService.changeOptionSoldOut(owner.userId(), menuOptionId, request.soldOut()));
    }

    @PatchMapping("/{menuId}/signature")
    public ApiResponse<MenuItemResponseVo> changeSignature(@AuthenticationPrincipal AuthUser owner,
                                                             @PathVariable Long menuId,
                                                             @Valid @RequestBody MenuSignatureRequestVo request) {
        return ApiResponse.success(menuService.changeSignature(owner.userId(), menuId, request.signature()));
    }

    @PutMapping("/{menuId}/image")
    public ApiResponse<MenuItemResponseVo> changeImage(@AuthenticationPrincipal AuthUser owner,
                                                         @PathVariable Long menuId,
                                                         @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(menuService.changeImage(owner.userId(), menuId, file));
    }

    @DeleteMapping("/{menuId}")
    public ApiResponse<Void> deleteMenu(@AuthenticationPrincipal AuthUser owner, @PathVariable Long menuId) {
        menuService.deleteMenu(owner.userId(), menuId);
        return ApiResponse.success(null);
    }
}
