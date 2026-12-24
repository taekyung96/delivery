package com.delivery.menu.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.menu.entity.MenuCategoryEntity;
import com.delivery.menu.entity.MenuEntity;
import com.delivery.menu.repository.MenuCategoryRepository;
import com.delivery.menu.repository.MenuRepository;
import com.delivery.menu.service.MenuCategoryService;
import com.delivery.menu.vo.MenuCategoryResponseVo;
import com.delivery.store.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 사장님 메뉴 카테고리 관리 구현.
 */
@Service
@RequiredArgsConstructor
public class MenuCategoryServiceImpl implements MenuCategoryService {

    private static final int NAME_MAX_LENGTH = 20;
    private static final int MAX_COUNT = 20;

    private final MenuCategoryRepository menuCategoryRepository;
    private final MenuRepository menuRepository;
    private final StoreService storeService;

    @Override
    @Transactional(readOnly = true)
    public List<MenuCategoryResponseVo> findMyCategories(Long ownerUserId) {
        return findByStore(storeService.requireMyStoreId(ownerUserId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuCategoryResponseVo> findCategoriesByStore(Long storeId) {
        return findByStore(storeId);
    }

    @Override
    @Transactional
    public MenuCategoryResponseVo createCategory(Long ownerUserId, String menuCategoryName) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        String name = validateName(menuCategoryName);
        // 잠금을 기다리는 동안 추가된 행까지 보려고 잠근 뒤 다시 조회한다
        menuCategoryRepository.lockAllByStoreId(storeId);
        List<MenuCategoryEntity> categories = menuCategoryRepository.findByStoreIdInDisplayOrder(storeId);
        requireUnusedName(categories, name, null);
        if (categories.size() >= MAX_COUNT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "카테고리는 20개까지 만들 수 있어요");
        }
        int sortOrder = categories.stream().mapToInt(MenuCategoryEntity::getSortOrder).max().orElse(-1) + 1;
        try {
            return MenuCategoryResponseVo.of(
                    menuCategoryRepository.saveAndFlush(MenuCategoryEntity.create(storeId, name, sortOrder)));
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 이름을 추가해 UK에 걸린 경우
            throw new BusinessException(ErrorCode.MENU_CATEGORY_DUPLICATED);
        }
    }

    @Override
    @Transactional
    public MenuCategoryResponseVo renameCategory(Long ownerUserId, Long menuCategoryId, String menuCategoryName) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        List<MenuCategoryEntity> categories = menuCategoryRepository.lockAllByStoreId(storeId);
        MenuCategoryEntity category = requireCategory(categories, menuCategoryId);
        String name = validateName(menuCategoryName);
        requireUnusedName(categories, name, menuCategoryId);
        category.rename(name);
        try {
            menuCategoryRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.MENU_CATEGORY_DUPLICATED);
        }
        return MenuCategoryResponseVo.of(category);
    }

    @Override
    @Transactional
    public void deleteCategory(Long ownerUserId, Long menuCategoryId) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        MenuCategoryEntity category =
                requireCategory(menuCategoryRepository.lockAllByStoreId(storeId), menuCategoryId);
        List<MenuEntity> menus = menuRepository.lockAllByStoreId(storeId);
        int next = menus.stream()
                .filter(menu -> menu.isUse() && menu.getMenuCategoryId() == null)
                .mapToInt(MenuEntity::getSortOrder)
                .max()
                .orElse(-1) + 1;
        // 삭제된 메뉴도 FK 때문에 함께 비운다
        List<MenuEntity> moved = menus.stream()
                .filter(menu -> Objects.equals(menu.getMenuCategoryId(), menuCategoryId))
                .sorted(Comparator.comparingInt(MenuEntity::getSortOrder).thenComparing(MenuEntity::getMenuId))
                .toList();
        for (MenuEntity menu : moved) {
            menu.moveTo(null, next++);
        }
        menuCategoryRepository.delete(category);
    }

    @Override
    @Transactional
    public List<MenuCategoryResponseVo> reorderCategories(Long ownerUserId, List<Long> menuCategoryIds) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        Map<Long, MenuCategoryEntity> categories = menuCategoryRepository.lockAllByStoreId(storeId).stream()
                .collect(Collectors.toMap(MenuCategoryEntity::getMenuCategoryId, Function.identity()));
        if (menuCategoryIds.size() != categories.size()
                || !new HashSet<>(menuCategoryIds).equals(categories.keySet())) {
            throw new BusinessException(ErrorCode.MENU_LIST_CHANGED);
        }
        for (int i = 0; i < menuCategoryIds.size(); i++) {
            categories.get(menuCategoryIds.get(i)).changeSortOrder(i);
        }
        return findByStore(storeId);
    }

    private List<MenuCategoryResponseVo> findByStore(Long storeId) {
        return menuCategoryRepository.findByStoreIdInDisplayOrder(storeId).stream()
                .map(MenuCategoryResponseVo::of)
                .toList();
    }

    private static MenuCategoryEntity requireCategory(List<MenuCategoryEntity> categories, Long menuCategoryId) {
        return categories.stream()
                .filter(category -> category.getMenuCategoryId().equals(menuCategoryId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_CATEGORY_NOT_FOUND));
    }

    private static void requireUnusedName(List<MenuCategoryEntity> categories, String name, Long exceptId) {
        if (categories.stream().anyMatch(category -> category.getMenuCategoryName().equals(name)
                && !category.getMenuCategoryId().equals(exceptId))) {
            throw new BusinessException(ErrorCode.MENU_CATEGORY_DUPLICATED);
        }
    }

    private static String validateName(String rawName) {
        String trimmed = rawName.trim();
        if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "카테고리 이름은 1~20자로 입력해 주세요");
        }
        return trimmed;
    }
}
