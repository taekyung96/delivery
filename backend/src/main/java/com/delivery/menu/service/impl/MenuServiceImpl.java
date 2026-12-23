package com.delivery.menu.service.impl;

import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.menu.entity.MenuCategoryEntity;
import com.delivery.menu.entity.MenuEntity;
import com.delivery.menu.repository.MenuCategoryRepository;
import com.delivery.menu.repository.MenuRepository;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuOptionGroupResponseVo;
import com.delivery.menu.vo.MenuOptionResponseVo;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuOrderRequestVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.store.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 사장님 메뉴 추가·수정·품절·사진·삭제 구현.
 */
@Service
@RequiredArgsConstructor
public class MenuServiceImpl implements MenuService {

    /** 대표 사진 저장 하위 폴더(ADR 0008). */
    private static final String IMAGE_PURPOSE = "menu";
    private static final int MENU_NAME_MAX_LENGTH = 50;
    private static final int MENU_DESCRIPTION_MAX_LENGTH = 100;
    private static final long MENU_PRICE_MAX = 1_000_000;

    /** 가게당 대표 메뉴 수(ADR 0028). */
    private static final int SIGNATURE_MAX_COUNT = 10;

    private final MenuRepository menuRepository;
    private final MenuCategoryRepository menuCategoryRepository;
    private final StoreService storeService;
    private final FileService fileService;
    private final MenuOptionEditor menuOptionEditor;

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponseVo> findMyMenus(Long ownerUserId) {
        return findMenusByStore(storeService.requireMyStoreId(ownerUserId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponseVo> findMenusByStore(Long storeId) {
        List<MenuEntity> menus = menuRepository.findActiveByStoreIdInDisplayOrder(storeId);
        Map<Long, Long> activeFileIds = fileService.findActiveFileIds(menus.stream()
                .map(MenuEntity::getImageAttachFileGroupId)
                .filter(Objects::nonNull)
                .toList());
        Map<Long, List<MenuOptionGroupResponseVo>> optionGroups = menuOptionEditor.findByMenuIds(menus.stream()
                .map(MenuEntity::getMenuId)
                .toList());
        return menus.stream()
                .map(menu -> MenuItemResponseVo.of(menu, menu.getImageAttachFileGroupId() == null
                        ? null
                        : activeFileIds.get(menu.getImageAttachFileGroupId()),
                        optionGroups.getOrDefault(menu.getMenuId(), List.of())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponseVo> findCustomerMenus(Long storeId) {
        return findMenusByStore(storeId).stream().map(MenuItemResponseVo::forCustomer).toList();
    }

    @Override
    @Transactional
    public MenuItemResponseVo createMenu(Long ownerUserId, MenuSaveRequestVo request) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        String menuName = validateMenuName(request.menuName());
        String menuDescription = validateMenuDescription(request.menuDescription());
        validatePrice(request.menuPrice());

        requireCategory(storeId, request.menuCategoryId());

        MenuEntity menu = MenuEntity.create(storeId, menuName, menuDescription, request.menuPrice());
        menu.moveTo(request.menuCategoryId(), nextSortOrder(storeId, request.menuCategoryId()));
        menuRepository.save(menu);
        if (request.optionGroups() != null) {
            menuOptionEditor.replace(menu.getMenuId(), request.optionGroups());
        }
        return toResponse(menu);
    }

    @Override
    @Transactional
    public MenuItemResponseVo updateMenu(Long ownerUserId, Long menuId, MenuSaveRequestVo request) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        // 카테고리를 먼저 잠근 뒤 메뉴를 읽는다 — 그사이 카테고리 삭제가 끼어들지 않게 한다
        requireCategory(storeId, request.menuCategoryId());
        // 두 화면이 동시에 저장해도 옵션 그룹이 두 벌 생기지 않게 메뉴를 잠근다
        MenuEntity menu = lockMenu(ownerUserId, menuId);
        String menuName = validateMenuName(request.menuName());
        String menuDescription = validateMenuDescription(request.menuDescription());
        validatePrice(request.menuPrice());

        menu.updateInfo(menuName, menuDescription, request.menuPrice());
        if (!Objects.equals(menu.getMenuCategoryId(), request.menuCategoryId())) {
            menu.moveTo(request.menuCategoryId(), nextSortOrder(storeId, request.menuCategoryId()));
        }
        if (request.optionGroups() != null) {
            menuOptionEditor.replace(menuId, request.optionGroups());
        }
        return toResponse(menu);
    }

    @Override
    @Transactional
    public MenuItemResponseVo changeSoldOut(Long ownerUserId, Long menuId, boolean soldOut) {
        MenuEntity menu = requireMenu(ownerUserId, menuId);
        menu.changeSoldOut(soldOut);
        return toResponse(menu);
    }

    @Override
    @Transactional
    public MenuOptionResponseVo changeOptionSoldOut(Long ownerUserId, Long menuOptionId, boolean soldOut) {
        Long menuId = menuOptionEditor.findMenuId(menuOptionId);
        // 메뉴 저장이 선택지를 지우는 것과 겹치지 않게 메뉴를 먼저 잠근다
        lockMenu(ownerUserId, menuId);
        return menuOptionEditor.changeSoldOut(menuOptionId, soldOut);
    }

    @Override
    @Transactional
    public MenuItemResponseVo changeSignature(Long ownerUserId, Long menuId, boolean signature) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        // 동시에 두 메뉴를 켜도 10개를 넘지 않게 가게의 메뉴를 모두 잠근 뒤 센다
        List<MenuEntity> menus = menuRepository.lockAllByStoreId(storeId).stream()
                .filter(MenuEntity::isUse)
                .toList();
        MenuEntity menu = menus.stream()
                .filter(candidate -> candidate.getMenuId().equals(menuId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
        if (signature && !menu.isSignature()
                && menus.stream().filter(MenuEntity::isSignature).count() >= SIGNATURE_MAX_COUNT) {
            throw new BusinessException(ErrorCode.MENU_SIGNATURE_LIMIT);
        }
        menu.changeSignature(signature);
        return toResponse(menu);
    }

    @Override
    public MenuItemResponseVo changeImage(Long ownerUserId, Long menuId, MultipartFile file) {
        // 가게 사진과 같은 이유로 이미지 검증·저장(FileService)은 DB 트랜잭션 밖에서 한다
        MenuEntity menu = requireMenu(ownerUserId, menuId);
        Long groupId = fileService.replaceImage(menu.getImageAttachFileGroupId(), IMAGE_PURPOSE, file);
        if (menu.getImageAttachFileGroupId() == null) {
            linkImageGroup(menu.getMenuId(), groupId);
        }
        Long activeFileId = fileService.findActiveFileId(groupId).orElse(null);
        return MenuItemResponseVo.of(menu, activeFileId, optionGroupsOf(menu));
    }

    @Override
    @Transactional
    public void deleteMenu(Long ownerUserId, Long menuId) {
        MenuEntity menu = requireMenu(ownerUserId, menuId);
        menu.delete();
    }

    @Override
    @Transactional
    public List<MenuItemResponseVo> reorderMenus(Long ownerUserId, MenuOrderRequestVo request) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        Set<Long> categoryIds = menuCategoryRepository.lockAllByStoreId(storeId).stream()
                .map(MenuCategoryEntity::getMenuCategoryId)
                .collect(Collectors.toSet());
        Map<Long, MenuEntity> menus = menuRepository.lockAllByStoreId(storeId).stream()
                .filter(MenuEntity::isUse)
                .collect(Collectors.toMap(MenuEntity::getMenuId, Function.identity()));

        // 보낸 배치가 지금 가게의 메뉴·카테고리와 정확히 맞는지 모두 확인한 뒤에 바꾼다
        Set<Long> seenCategories = new HashSet<>();
        Set<Long> seenMenus = new HashSet<>();
        for (MenuOrderRequestVo.Group group : request.groups()) {
            Long categoryId = group.menuCategoryId();
            if (!seenCategories.add(categoryId) || (categoryId != null && !categoryIds.contains(categoryId))
                    || !group.menuIds().stream().allMatch(id -> menus.containsKey(id) && seenMenus.add(id))) {
                throw new BusinessException(ErrorCode.MENU_LIST_CHANGED);
            }
        }
        if (seenMenus.size() != menus.size()) {
            throw new BusinessException(ErrorCode.MENU_LIST_CHANGED);
        }

        for (MenuOrderRequestVo.Group group : request.groups()) {
            for (int i = 0; i < group.menuIds().size(); i++) {
                menus.get(group.menuIds().get(i)).moveTo(group.menuCategoryId(), i);
            }
        }
        return findMenusByStore(storeId);
    }

    /** 가게의 카테고리를 잠그고, 고른 카테고리가 있으면 그 안에 있는지 확인한다. */
    private void requireCategory(Long storeId, Long menuCategoryId) {
        // 분류 없음으로 옮기는 저장도 카테고리 삭제와 순서대로 처리되도록 항상 잠근다
        boolean found = menuCategoryRepository.lockAllByStoreId(storeId).stream()
                .anyMatch(category -> category.getMenuCategoryId().equals(menuCategoryId));
        if (menuCategoryId != null && !found) {
            throw new BusinessException(ErrorCode.MENU_CATEGORY_NOT_FOUND);
        }
    }

    private int nextSortOrder(Long storeId, Long menuCategoryId) {
        return menuRepository.findActiveByStoreIdInDisplayOrder(storeId).stream()
                .filter(menu -> Objects.equals(menu.getMenuCategoryId(), menuCategoryId))
                .mapToInt(MenuEntity::getSortOrder)
                .max()
                .orElse(-1) + 1;
    }

    private void linkImageGroup(Long menuId, Long groupId) {
        MenuEntity menu = menuRepository.findById(menuId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
        menu.linkImageGroup(groupId);
        menuRepository.save(menu);
    }

    private MenuEntity requireMenu(Long ownerUserId, Long menuId) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        return menuRepository.findActiveByMenuIdAndStoreId(menuId, storeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
    }

    private MenuEntity lockMenu(Long ownerUserId, Long menuId) {
        Long storeId = storeService.requireMyStoreId(ownerUserId);
        return menuRepository.lockActiveByMenuIdAndStoreId(menuId, storeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
    }

    private List<MenuOptionGroupResponseVo> optionGroupsOf(MenuEntity menu) {
        return menuOptionEditor.findByMenuIds(List.of(menu.getMenuId())).getOrDefault(menu.getMenuId(), List.of());
    }

    private MenuItemResponseVo toResponse(MenuEntity menu) {
        Long activeFileId = menu.getImageAttachFileGroupId() == null
                ? null
                : fileService.findActiveFileId(menu.getImageAttachFileGroupId()).orElse(null);
        return MenuItemResponseVo.of(menu, activeFileId, optionGroupsOf(menu));
    }

    /** 앞뒤 공백을 지우고 1~50자인지 확인한다 (D7). */
    private String validateMenuName(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty() || trimmed.length() > MENU_NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "메뉴 이름은 1~50자로 입력해 주세요");
        }
        return trimmed;
    }

    /** 앞뒤 공백을 지우고 0~100자인지 확인한다. 비어 있으면 null로 저장한다 (D1, D7). */
    private String validateMenuDescription(String rawDescription) {
        String trimmed = rawDescription == null ? "" : rawDescription.trim();
        if (trimmed.length() > MENU_DESCRIPTION_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "메뉴 설명은 100자 이하로 입력해 주세요");
        }
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** 0~1,000,000원 범위인지 확인한다 (D7). */
    private void validatePrice(long price) {
        if (price < 0 || price > MENU_PRICE_MAX) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "가격은 0~1,000,000원으로 입력해 주세요");
        }
    }
}
