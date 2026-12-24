"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { SelectField } from "@/components/common/SelectField";
import {
    OPTION_GROUP_MAX,
    optionRuleLabel,
    tempOptionId,
} from "@/lib/utils/menuOption";
import type { MenuItem, MenuOptionGroupDraft } from "@/types/menu";

interface OptionCopyDialogProps {
    /** 옵션이 있는 다른 메뉴. */
    sources: MenuItem[];
    /** 지금 메뉴의 옵션. 이름이 같은 옵션은 가져올 수 없다. */
    current: MenuOptionGroupDraft[];
    onClose: () => void;
    onCopy: (groups: MenuOptionGroupDraft[]) => void;
}

/** 다른 메뉴의 옵션을 골라 복사한다. 복사본은 원래 메뉴와 연결되지 않는다. */
export function OptionCopyDialog({
    sources,
    current,
    onClose,
    onCopy,
}: OptionCopyDialogProps) {
    const [menuId, setMenuId] = useState(sources[0].menuId);
    const source = sources.find((m) => m.menuId === menuId) ?? sources[0];
    const taken = new Set(current.map((g) => g.optionGroupName));
    const [picked, setPicked] = useState<Set<number>>(new Set());
    const selected = source.optionGroups.filter(
        (g) => picked.has(g.menuOptionGroupId) && !taken.has(g.optionGroupName),
    );
    const tooMany = current.length + selected.length > OPTION_GROUP_MAX;

    function toggle(id: number) {
        setPicked((prev) => {
            const next = new Set(prev);
            if (!next.delete(id)) {
                next.add(id);
            }
            return next;
        });
    }

    function handleCopy() {
        onCopy(
            selected.map((group) => ({
                ...group,
                menuOptionGroupId: tempOptionId(),
                options: group.options.map((option) => ({
                    menuOptionId: tempOptionId(),
                    optionName: option.optionName,
                    extraAmount: option.extraAmount,
                })),
            })),
        );
    }

    return (
        <Dialog open onClose={onClose} title="다른 메뉴에서 가져오기">
            <p className="text-label text-text-secondary">
                고른 옵션을 이 메뉴에 똑같이 만들어요. 가져온 뒤에 바꿔도 원래
                메뉴는 그대로예요.
            </p>
            <SelectField
                label="어느 메뉴에서 가져올까요?"
                value={source.menuId}
                onChange={(event) => {
                    setMenuId(Number(event.target.value));
                    setPicked(new Set());
                }}
            >
                {sources.map((menu) => (
                    <option key={menu.menuId} value={menu.menuId}>
                        {menu.menuName}
                    </option>
                ))}
            </SelectField>
            <div className="flex flex-col gap-2">
                {source.optionGroups.map((group) => {
                    const locked = taken.has(group.optionGroupName);
                    const checked =
                        !locked && picked.has(group.menuOptionGroupId);
                    return (
                        <label
                            key={group.menuOptionGroupId}
                            className={`flex min-h-15 items-center gap-3 rounded-md px-4 py-2 ${
                                checked
                                    ? "border-2 border-primary bg-primary-surface"
                                    : "border-2 border-border-default"
                            } ${locked ? "bg-bg-subtle opacity-60" : ""}`}
                        >
                            <input
                                type="checkbox"
                                checked={checked}
                                disabled={locked}
                                onChange={() => toggle(group.menuOptionGroupId)}
                                className="size-6 shrink-0 accent-primary"
                            />
                            <span className="flex min-w-0 flex-col">
                                <strong className="text-body-sm text-text-primary">
                                    {group.optionGroupName}
                                </strong>
                                <span className="text-caption text-text-secondary">
                                    {locked
                                        ? "이미 같은 이름의 옵션이 있어요"
                                        : `${optionRuleLabel(group)} · ${group.options.map((o) => o.optionName).join(", ")}`}
                                </span>
                            </span>
                        </label>
                    );
                })}
            </div>
            {tooMany && (
                <p role="alert" className="text-caption text-danger-text">
                    옵션은 {OPTION_GROUP_MAX}개까지 만들 수 있어요
                </p>
            )}
            <div className="flex justify-end gap-2">
                <Button variant="secondary" size="medium" onClick={onClose}>
                    취소
                </Button>
                <Button
                    size="medium"
                    disabled={selected.length === 0 || tooMany}
                    onClick={handleCopy}
                >
                    {selected.length > 0
                        ? `${selected.length}개 가져오기`
                        : "가져오기"}
                </Button>
            </div>
        </Dialog>
    );
}
