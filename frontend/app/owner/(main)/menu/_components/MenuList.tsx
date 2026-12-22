"use client";

import { PictureFrame } from "@/components/common/PictureFrame";
import { Switch } from "@/components/common/Switch";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { MenuItem } from "@/types/menu";

interface MenuListProps {
    items: MenuItem[];
    /** 태블릿·PC에서 선택된 행에 파란 테두리를 준다. 모바일은 선택 개념이 없어 넘기지 않는다. */
    selectedMenuId?: number | null;
    /** 사진·이름 부분을 눌렀을 때. 모바일은 수정 화면 이동, 태블릿·PC는 패널 선택에 쓴다. */
    onSelect: (menu: MenuItem) => void;
    /** 판매 스위치(켜짐 = 판매 중)는 옵티미스틱이라(F5) 누르는 즉시 반영되고 잠그지 않는다. */
    onSoldOutChange: (menu: MenuItem, soldOut: boolean) => void;
}

/**
 * 메뉴 목록 행들 (시안 OwnerMenu·OwnerMobileMenu). 태블릿·PC 왼쪽 목록과 모바일 목록
 * 화면이 같은 컴포넌트를 그대로 쓴다.
 */
export function MenuList({
    items,
    selectedMenuId,
    onSelect,
    onSoldOutChange,
}: MenuListProps) {
    return (
        <ul className="flex flex-col gap-2">
            {items.map((menu) => {
                const selected = selectedMenuId === menu.menuId;
                return (
                    <li
                        key={menu.menuId}
                        className={`flex items-center gap-3 rounded-lg p-3 ${
                            selected
                                ? "border-2 border-primary bg-primary-surface"
                                : "border border-border-default"
                        }`}
                    >
                        <button
                            type="button"
                            data-leave={selected ? undefined : ""}
                            onClick={() => onSelect(menu)}
                            className="flex min-w-0 flex-1 items-center gap-3 text-left"
                        >
                            <PictureFrame
                                src={menu.imageUrl}
                                alt={`${menu.menuName} 사진`}
                                placeholderLabel=""
                                shape="square"
                                className="size-14 shrink-0"
                            />
                            <div className="flex min-w-0 flex-col">
                                <span className="truncate text-body-sm font-bold text-text-primary">
                                    {menu.menuName}
                                </span>
                                <span className="text-label text-text-secondary tabular-nums">
                                    {formatPrice(menu.menuPrice)}
                                </span>
                            </div>
                        </button>
                        <div className="flex shrink-0 items-center gap-2">
                            <span
                                className={`text-caption ${menu.soldOut ? "text-text-tertiary" : "font-bold text-primary"}`}
                            >
                                {menu.soldOut ? "품절" : "판매 중"}
                            </span>
                            <Switch
                                checked={!menu.soldOut}
                                onChange={(next) =>
                                    onSoldOutChange(menu, !next)
                                }
                                label={`${menu.menuName} 판매`}
                            />
                        </div>
                    </li>
                );
            })}
        </ul>
    );
}
