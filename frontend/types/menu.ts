/**
 * 메뉴 한 건. backend MenuItemResponseVo와 짝을 이룬다.
 */
export interface MenuItem {
    menuId: number;
    /** 없으면 "분류 없음". */
    menuCategoryId: number | null;
    menuName: string;
    menuDescription: string | null;
    menuPrice: number;
    soldOut: boolean;
    signature: boolean;
    imageUrl: string | null;
}

/**
 * 메뉴 추가·수정 요청. backend MenuSaveRequestVo와 짝을 이룬다.
 */
export interface MenuSaveRequest {
    menuName: string;
    menuDescription: string | null;
    menuPrice: number;
    menuCategoryId: number | null;
}

/** 메뉴 카테고리 한 건. */
export interface MenuCategory {
    menuCategoryId: number;
    menuCategoryName: string;
}

/** 메뉴 순서 저장에 보내는 카테고리 묶음. backend MenuOrderRequestVo.Group과 짝을 이룬다. */
export interface MenuOrderGroup {
    menuCategoryId: number | null;
    menuIds: number[];
}
