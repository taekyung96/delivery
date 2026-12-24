"use client";

import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { PictureFrame } from "@/components/common/PictureFrame";
import { QuantityStepper } from "@/components/common/QuantityStepper";
import { useCartQuote } from "@/hooks/useCartQuote";
import { formatPrice } from "@/lib/utils/formatPrice";
import { optionRuleLabel } from "@/lib/utils/menuOption";
import type { MenuItem, MenuOptionGroup } from "@/types/menu";
import type { CartItem } from "@/types/order";
import { OptionChoice } from "./OptionChoice";

/** 옵션과 수량을 골라 담는 창. 버튼 금액은 서버 미리보기 값이다. */
export function MenuAddDialog({
    storeId,
    menu,
    onClose,
    onAdd,
}: {
    storeId: number;
    menu: MenuItem;
    onClose: () => void;
    onAdd: (item: CartItem) => void;
}) {
    const [selected, setSelected] = useState<number[]>([]);
    const [quantity, setQuantity] = useState(1);
    const item = { menuId: menu.menuId, menuOptionIds: selected, quantity };
    const { quote, error, reload } = useCartQuote({ storeId, items: [item] });
    const line = quote?.items[0];
    const missing = menu.optionGroups.some(
        (group) =>
            group.required &&
            !group.options.some((o) => selected.includes(o.menuOptionId)),
    );

    function toggle(group: MenuOptionGroup, id: number, checked: boolean) {
        const inGroup = new Set(group.options.map((o) => o.menuOptionId));
        setSelected((current) => {
            // 하나만 고르는 필수 그룹은 같은 그룹의 선택을 바꿔 넣는다
            if (group.required && group.maxSelectCount === 1) {
                return [...current.filter((value) => !inGroup.has(value)), id];
            }
            return checked
                ? [...current, id]
                : current.filter((value) => value !== id);
        });
    }

    let label = line ? `${formatPrice(line.lineAmount)} 담기` : "담기";
    if (missing) {
        label = "필수 옵션을 골라 주세요";
    } else if (line?.unavailableReason) {
        label = line.unavailableReason;
    }

    return (
        <Dialog open onClose={onClose} title={menu.menuName} hideTitle>
            <PictureFrame
                src={menu.imageUrl}
                alt=""
                placeholderLabel="메뉴 사진"
                className="-mx-6 aspect-auto! h-45 w-auto! shrink-0 rounded-none! md:-mx-8"
            />
            <div className="flex flex-col gap-1">
                <p aria-hidden="true" className="text-title-3 font-bold">
                    {menu.menuName}
                </p>
                {menu.menuDescription && (
                    <p className="text-body-sm text-text-secondary">
                        {menu.menuDescription}
                    </p>
                )}
                <p className="text-heading font-bold">
                    {formatPrice(menu.menuPrice)}
                </p>
            </div>
            {menu.optionGroups.map((group) => {
                const radio = group.required && group.maxSelectCount === 1;
                const count = group.options.filter((o) =>
                    selected.includes(o.menuOptionId),
                ).length;
                return (
                    <fieldset
                        key={group.menuOptionGroupId}
                        className="flex flex-col gap-1"
                    >
                        <legend className="flex w-full items-center justify-between gap-2">
                            <span className="text-body font-bold">
                                {group.optionGroupName}
                            </span>
                            <Badge
                                variant={group.required ? "primary" : "neutral"}
                                size="small"
                            >
                                {optionRuleLabel(group)}
                            </Badge>
                        </legend>
                        {group.options.map((option) => {
                            const checked = selected.includes(
                                option.menuOptionId,
                            );
                            return (
                                <OptionChoice
                                    key={option.menuOptionId}
                                    type={radio ? "radio" : "checkbox"}
                                    group={group.menuOptionGroupId}
                                    option={option}
                                    checked={checked}
                                    disabled={
                                        option.soldOut ||
                                        (!radio &&
                                            !checked &&
                                            count >= group.maxSelectCount)
                                    }
                                    onChange={(value) =>
                                        toggle(
                                            group,
                                            option.menuOptionId,
                                            value,
                                        )
                                    }
                                />
                            );
                        })}
                    </fieldset>
                );
            })}
            <div className="flex items-center justify-between gap-3">
                <span className="text-body font-bold">수량</span>
                <QuantityStepper
                    name={menu.menuName}
                    value={quantity}
                    onChange={setQuantity}
                />
            </div>
            <div className="sticky -bottom-6 -mb-6 flex flex-col gap-2 bg-white pt-3 pb-6 md:-bottom-8 md:-mb-8 md:pb-8">
                {error && (
                    <p role="alert" className="text-caption text-danger-text">
                        {error}{" "}
                        <button
                            type="button"
                            onClick={reload}
                            className="font-bold underline"
                        >
                            다시 시도
                        </button>
                    </p>
                )}
                <Button
                    size="medium"
                    disabled={missing || !line || !!line.unavailableReason}
                    onClick={() => onAdd(item)}
                >
                    {label}
                </Button>
            </div>
        </Dialog>
    );
}
