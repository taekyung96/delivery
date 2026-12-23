package com.delivery.menu.service;

import com.delivery.menu.vo.MenuCategoryResponseVo;

import java.util.List;

/**
 * 사장님 메뉴 카테고리 관리. 로그인한 사장님 가게의 카테고리만 다룬다 — 남의 것·없는 것은 MENU_CATEGORY_NOT_FOUND.
 */
public interface MenuCategoryService {

    List<MenuCategoryResponseVo> findMyCategories(Long ownerUserId);

    /** 가게의 카테고리 목록(화면 순서). 소유 확인이 없어 손님 조회에서만 쓴다. */
    List<MenuCategoryResponseVo> findCategoriesByStore(Long storeId);

    /** 맨 뒤에 추가한다. 이름 1~20자, 가게 안 중복 불가, 가게당 최대 20개. */
    MenuCategoryResponseVo createCategory(Long ownerUserId, String menuCategoryName);

    MenuCategoryResponseVo renameCategory(Long ownerUserId, Long menuCategoryId, String menuCategoryName);

    /** 카테고리를 지운다. 메뉴는 "분류 없음"의 맨 뒤로 원래 순서대로 옮긴다. */
    void deleteCategory(Long ownerUserId, Long menuCategoryId);

    /** 카테고리 순서를 저장한다. 지금 카테고리 집합과 다르면 MENU_LIST_CHANGED. */
    List<MenuCategoryResponseVo> reorderCategories(Long ownerUserId, List<Long> menuCategoryIds);
}
