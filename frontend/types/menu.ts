/**
 * 메뉴 한 건. backend MenuItemResponseVo와 짝을 이룬다.
 */
export interface MenuItem {
    menuId: number;
    menuName: string;
    menuDescription: string | null;
    menuPrice: number;
    soldOut: boolean;
    imageUrl: string | null;
}

/**
 * 메뉴 추가·수정 요청. backend MenuSaveRequestVo와 짝을 이룬다.
 */
export interface MenuSaveRequest {
    menuName: string;
    menuDescription: string | null;
    menuPrice: number;
}
