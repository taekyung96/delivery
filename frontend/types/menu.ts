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
    optionGroups: MenuOptionGroup[];
}

/** 메뉴 옵션 그룹. backend MenuOptionGroupResponseVo와 짝을 이룬다. */
export interface MenuOptionGroup {
    menuOptionGroupId: number;
    optionGroupName: string;
    required: boolean;
    maxSelectCount: number;
    options: MenuOption[];
}

/** 옵션 선택지. backend MenuOptionResponseVo와 짝을 이룬다. */
export interface MenuOption {
    menuOptionId: number;
    optionName: string;
    extraAmount: number;
    soldOut: boolean;
}

/**
 * 고치는 중인 옵션 그룹. 아직 저장하지 않은 그룹·선택지의 ID는 음수다(저장 요청에서는 null).
 */
export type MenuOptionGroupDraft = Omit<MenuOptionGroup, "options"> & {
    options: Omit<MenuOption, "soldOut">[];
};

/**
 * 메뉴 추가·수정 요청. backend MenuSaveRequestVo와 짝을 이룬다.
 */
export interface MenuSaveRequest {
    menuName: string;
    menuDescription: string | null;
    menuPrice: number;
    menuCategoryId: number | null;
    /** 배열 순서가 표시 순서. null이면 옵션을 그대로 둔다. */
    optionGroups: MenuOptionGroupInput[] | null;
}

/** 저장 요청의 옵션 그룹. ID가 null이면 새로 만든다. */
export interface MenuOptionGroupInput {
    menuOptionGroupId: number | null;
    optionGroupName: string;
    required: boolean;
    maxSelectCount: number;
    options: {
        menuOptionId: number | null;
        optionName: string;
        extraAmount: number;
    }[];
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

/** 손님이 보는 가게 메뉴판. backend MenuBoardResponseVo와 짝을 이룬다. */
export interface MenuBoard {
    categories: MenuCategory[];
    menus: MenuItem[];
}
