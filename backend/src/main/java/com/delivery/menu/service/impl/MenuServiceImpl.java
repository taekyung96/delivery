package com.delivery.menu.service.impl;

import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.menu.entity.MenuEntity;
import com.delivery.menu.repository.MenuRepository;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.store.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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

    private final MenuRepository menuRepository;
    private final StoreService storeService;
    private final FileService fileService;

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponseVo> findMyMenus(Long ownerUserId) {
        return findMenusByStore(requireStoreId(ownerUserId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponseVo> findMenusByStore(Long storeId) {
        return menuRepository.findActiveByStoreIdOrderByMenuIdAsc(storeId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public MenuItemResponseVo createMenu(Long ownerUserId, MenuSaveRequestVo request) {
        Long storeId = requireStoreId(ownerUserId);
        String menuName = validateMenuName(request.menuName());
        String menuDescription = validateMenuDescription(request.menuDescription());
        validatePrice(request.menuPrice());

        MenuEntity menu = menuRepository.save(
                MenuEntity.create(storeId, menuName, menuDescription, request.menuPrice()));
        return toResponse(menu);
    }

    @Override
    @Transactional
    public MenuItemResponseVo updateMenu(Long ownerUserId, Long menuId, MenuSaveRequestVo request) {
        MenuEntity menu = requireMenu(ownerUserId, menuId);
        String menuName = validateMenuName(request.menuName());
        String menuDescription = validateMenuDescription(request.menuDescription());
        validatePrice(request.menuPrice());

        menu.updateInfo(menuName, menuDescription, request.menuPrice());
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
    public MenuItemResponseVo changeImage(Long ownerUserId, Long menuId, MultipartFile file) {
        // 가게 사진과 같은 이유로 이미지 검증·저장(FileService)은 DB 트랜잭션 밖에서 한다
        MenuEntity menu = requireMenu(ownerUserId, menuId);
        Long groupId = fileService.replaceImage(menu.getImageAttachFileGroupId(), IMAGE_PURPOSE, file);
        if (menu.getImageAttachFileGroupId() == null) {
            linkImageGroup(menu.getMenuId(), groupId);
        }
        Long activeFileId = fileService.findActiveFileId(groupId).orElse(null);
        return MenuItemResponseVo.of(menu, activeFileId);
    }

    @Override
    @Transactional
    public void deleteMenu(Long ownerUserId, Long menuId) {
        MenuEntity menu = requireMenu(ownerUserId, menuId);
        menu.delete();
    }

    private void linkImageGroup(Long menuId, Long groupId) {
        MenuEntity menu = menuRepository.findById(menuId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
        menu.linkImageGroup(groupId);
        menuRepository.save(menu);
    }

    private Long requireStoreId(Long ownerUserId) {
        return storeService.findMyStore(ownerUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND))
                .storeId();
    }

    private MenuEntity requireMenu(Long ownerUserId, Long menuId) {
        Long storeId = requireStoreId(ownerUserId);
        return menuRepository.findActiveByMenuIdAndStoreId(menuId, storeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
    }

    private MenuItemResponseVo toResponse(MenuEntity menu) {
        Long activeFileId = menu.getImageAttachFileGroupId() == null
                ? null
                : fileService.findActiveFileId(menu.getImageAttachFileGroupId()).orElse(null);
        return MenuItemResponseVo.of(menu, activeFileId);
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
