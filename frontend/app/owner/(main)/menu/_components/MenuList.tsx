"use client";

import type { ReactNode } from "react";
import { Badge } from "@/components/common/Badge";
import { PictureFrame } from "@/components/common/PictureFrame";
import { Switch } from "@/components/common/Switch";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { SortGroup } from "@/lib/utils/menuOrder";
import type { MenuItem } from "@/types/menu";
import { DragSortList } from "@/components/common/DragSortList";

interface MenuListProps {
    groups: SortGroup[];
    items: MenuItem[];
    /** 태블릿·PC에서 선택된 행에 파란 테두리를 준다. 모바일은 선택 개념이 없어 넘기지 않는다. */
    selectedMenuId?: number | null;
    /** 사진·이름 부분을 눌렀을 때. 모바일은 수정 화면 이동, 태블릿·PC는 패널 선택에 쓴다. */
    onSelect: (menu: MenuItem) => void;
    /** 판매 스위치(켜짐 = 판매 중)는 옵티미스틱이라(F5) 누르는 즉시 반영되고 잠그지 않는다. */
    onSoldOutChange: (menu: MenuItem, soldOut: boolean) => void;
    /** 메뉴를 다른 자리로 끌어 놓았을 때. */
    onMove: (menuId: number, toKey: number | null, index: number) => void;
}

/**
 * 카테고리별 메뉴 목록 (시안 OwnerMenuCategories·OwnerMobileMenuCategories). 태블릿·PC 왼쪽 목록과
 * 모바일 목록 화면이 같은 컴포넌트를 그대로 쓴다.
 */
export function MenuList({
    groups,
    items,
    selectedMenuId,
    onSelect,
    onSoldOutChange,
    onMove,
}: MenuListProps) {
    const byId = new Map(items.map((menu) => [menu.menuId, menu]));

    function renderRow(menuId: number, handle: ReactNode) {
        const menu = byId.get(menuId);
        if (!menu) {
            return null;
        }
        const selected = selectedMenuId === menu.menuId;
        return (
            <div
                className={`@container flex items-center gap-3 rounded-lg p-3 ${
                    selected
                        ? "border-2 border-primary bg-primary-surface"
                        : "border border-border-default bg-white"
                }`}
            >
                {handle}
                <button
                    type="button"
                    data-leave={selected ? undefined : ""}
                    onClick={() => onSelect(menu)}
                    className="flex min-w-0 flex-1 items-center gap-3 text-left"
                >
                    {/* 줄이 좁으면(세로 태블릿·작은 휴대폰) 사진을 숨겨 이름 자리를 남긴다 */}
                    <PictureFrame
                        src={menu.imageUrl}
                        alt={`${menu.menuName} 사진`}
                        placeholderLabel=""
                        shape="square"
                        className="hidden size-14 shrink-0 @2xs:block"
                    />
                    <div className="flex min-w-0 flex-1 flex-col">
                        {/* 자리가 좁으면 배지만 다음 줄로 내린다 */}
                        <span className="flex min-w-0 flex-wrap items-center gap-x-1">
                            <span className="max-w-max min-w-0 grow truncate text-body-sm font-bold text-text-primary">
                                {menu.menuName}
                            </span>
                            {menu.signature && (
                                <Badge variant="primary" size="small">
                                    대표
                                </Badge>
                            )}
                        </span>
                        <span className="text-label text-text-secondary tabular-nums">
                            {formatPrice(menu.menuPrice)}
                        </span>
                    </div>
                </button>
                <div className="flex shrink-0 flex-col items-center gap-1 @3xs:flex-row @3xs:gap-2">
                    <span
                        className={`text-caption ${menu.soldOut ? "text-text-tertiary" : "font-bold text-primary"}`}
                    >
                        {menu.soldOut ? "품절" : "판매 중"}
                    </span>
                    <Switch
                        checked={!menu.soldOut}
                        onChange={(next) => onSoldOutChange(menu, !next)}
                        label={`${menu.menuName} 판매`}
                    />
                </div>
            </div>
        );
    }

    return (
        <div className="flex min-w-0 flex-col gap-4">
            <DragSortList
                groups={groups}
                nameOf={(id) => byId.get(id)?.menuName ?? "메뉴"}
                renderRow={renderRow}
                renderGroup={(group, list) =>
                    group.name ? (
                        <section
                            aria-label={group.name}
                            className="flex flex-col gap-2"
                        >
                            <h2 className="flex items-center gap-2 text-body-sm font-bold text-text-primary">
                                {group.name}
                                <span className="text-caption font-medium text-text-tertiary">
                                    {group.ids.length}
                                </span>
                            </h2>
                            {list}
                        </section>
                    ) : (
                        list
                    )
                }
                emptyText="아직 메뉴가 없어요"
                onMove={onMove}
            />
        </div>
    );
}
