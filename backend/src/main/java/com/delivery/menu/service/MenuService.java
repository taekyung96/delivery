package com.delivery.menu.service;

import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuOptionResponseVo;
import com.delivery.menu.vo.MenuOrderRequestVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 사장님 메뉴 추가·수정·품절·사진·삭제. 로그인한 사장님의 가게에 속한 메뉴만 다룬다 — 가게가 없으면
 * STORE_NOT_FOUND, 남의 메뉴 ID면 MENU_NOT_FOUND (D6).
 */
public interface MenuService {

    /** 로그인한 사장님 가게의 메뉴 목록. 삭제 제외, 화면 순서. */
    List<MenuItemResponseVo> findMyMenus(Long ownerUserId);

    /** 가게의 메뉴 목록(삭제 제외, 화면 순서). 소유 확인이 없어 운영자 조회에서만 쓴다. */
    List<MenuItemResponseVo> findMenusByStore(Long storeId);

    /** 손님에게 보이는 메뉴 목록. 필수 옵션 그룹의 선택지가 모두 품절이면 메뉴도 품절로 준다 (ADR 0030). */
    List<MenuItemResponseVo> findCustomerMenus(Long storeId);

    /** 메뉴 전체 배치(카테고리·순서)를 저장한다. 지금 메뉴 집합과 다르면 MENU_LIST_CHANGED. */
    List<MenuItemResponseVo> reorderMenus(Long ownerUserId, MenuOrderRequestVo request);

    /** 새 메뉴를 만든다. 이름·설명·가격을 검증한다 (D7). */
    MenuItemResponseVo createMenu(Long ownerUserId, MenuSaveRequestVo request);

    /** 메뉴 이름·설명·가격·옵션을 바꾼다. */
    MenuItemResponseVo updateMenu(Long ownerUserId, Long menuId, MenuSaveRequestVo request);

    /** 품절 상태를 즉시 전환한다. */
    MenuItemResponseVo changeSoldOut(Long ownerUserId, Long menuId, boolean soldOut);

    /** 옵션 선택지의 품절 상태를 즉시 전환한다. 내 가게의 판매 메뉴가 아니면 MENU_NOT_FOUND. */
    MenuOptionResponseVo changeOptionSoldOut(Long ownerUserId, Long menuOptionId, boolean soldOut);

    /** 대표 메뉴 표시를 즉시 전환한다. 이미 10개인데 새로 켜면 MENU_SIGNATURE_LIMIT. */
    MenuItemResponseVo changeSignature(Long ownerUserId, Long menuId, boolean signature);

    /** 대표 사진을 올려 즉시 교체한다. 파일 검증은 FileService가 한다. */
    MenuItemResponseVo changeImage(Long ownerUserId, Long menuId, MultipartFile file);

    /** 메뉴를 숨김 삭제한다(use_yn='N') (D5). */
    void deleteMenu(Long ownerUserId, Long menuId);
}
