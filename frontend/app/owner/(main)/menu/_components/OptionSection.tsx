"use client";

import { useEffect, useRef, useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { Switch } from "@/components/common/Switch";
import { formatPrice } from "@/lib/utils/formatPrice";
import {
    OPTION_GROUP_MAX,
    optionRuleLabel,
    tempOptionId,
} from "@/lib/utils/menuOption";
import type { MenuItem, MenuOptionGroupDraft } from "@/types/menu";
import { DragSortList } from "@/components/common/DragSortList";
import { OptionCopyDialog } from "./OptionCopyDialog";
import { OptionGroupDialog } from "./OptionGroupDialog";
import { PlusIcon } from "@/components/common/PlusIcon";

type Editing =
    | { kind: "copy" }
    | { kind: "group"; group: MenuOptionGroupDraft; isNew: boolean };

interface OptionSectionProps {
    /** 폼에 담긴 옵션. */
    groups: MenuOptionGroupDraft[];
    onChange: (groups: MenuOptionGroupDraft[]) => void;
    /** 저장돼 있는 메뉴. 추가 모드면 null. 선택지 품절 값은 여기서 읽는다. */
    menu: MenuItem | null;
    /** 옵션을 가져올 수 있는 다른 메뉴(옵션이 있는 것만). */
    sources: MenuItem[];
    disabled: boolean;
    onSoldOutChange: (menuOptionId: number, soldOut: boolean) => void;
}

/**
 * 메뉴 폼 아래의 옵션 영역 (ADR 0030). 여기서 고친 내용은 폼에만 담고 메뉴를 저장해야 서버에 간다.
 * 선택지 품절 스위치만 바로 바뀐다.
 */
export function OptionSection({
    groups,
    onChange,
    menu,
    sources,
    disabled,
    onSoldOutChange,
}: OptionSectionProps) {
    const [editing, setEditing] = useState<Editing | null>(null);
    const closingRef = useRef(false);
    const soldOutIds = new Set(
        menu?.optionGroups
            .flatMap((group) => group.options)
            .filter((option) => option.soldOut)
            .map((option) => option.menuOptionId),
    );

    // 편집 화면은 주소를 바꾸지 않고 방문 기록만 하나 쌓는다 — 뒤로 가기를 누르면 폼으로 돌아온다
    useEffect(() => {
        if (!editing) {
            return;
        }
        function handlePopState() {
            closingRef.current = false;
            setEditing(null);
        }
        window.addEventListener("popstate", handlePopState);
        return () => window.removeEventListener("popstate", handlePopState);
    }, [editing]);

    function open(next: Editing) {
        window.history.pushState(null, "");
        setEditing(next);
    }

    function close() {
        // 연달아 눌러 두 화면 뒤로 가지 않게 한다
        if (!closingRef.current) {
            closingRef.current = true;
            window.history.back();
        }
    }

    function openNew() {
        open({
            kind: "group",
            isNew: true,
            group: {
                menuOptionGroupId: tempOptionId(),
                optionGroupName: "",
                required: false,
                maxSelectCount: 1,
                options: [
                    {
                        menuOptionId: tempOptionId(),
                        optionName: "",
                        extraAmount: 0,
                    },
                ],
            },
        });
    }

    const byId = new Map(groups.map((g) => [g.menuOptionGroupId, g]));

    return (
        <section
            aria-label="옵션"
            className="flex flex-col gap-2 border-t border-border-default pt-3"
        >
            <div className="flex min-h-11 items-center justify-between gap-3">
                <h3 className="text-body-sm font-bold text-text-primary">
                    옵션{" "}
                    <span className="text-caption font-medium text-text-tertiary">
                        {groups.length}
                    </span>
                </h3>
                {sources.length > 0 && (
                    <button
                        type="button"
                        disabled={disabled}
                        onClick={() => open({ kind: "copy" })}
                        className="min-h-11 px-2 text-label font-bold text-primary"
                    >
                        다른 메뉴에서 가져오기
                    </button>
                )}
            </div>
            {groups.length > 0 && (
                <DragSortList
                    groups={[
                        {
                            key: null,
                            name: "",
                            ids: groups.map((g) => g.menuOptionGroupId),
                        },
                    ]}
                    nameOf={(id) => byId.get(id)?.optionGroupName ?? ""}
                    onMove={(id, _key, index) => {
                        const next = groups.filter(
                            (g) => g.menuOptionGroupId !== id,
                        );
                        next.splice(index, 0, byId.get(id)!);
                        onChange(next);
                    }}
                    renderRow={(id, handle) => {
                        const group = byId.get(id);
                        if (!group) {
                            return null;
                        }
                        return (
                            <div className="rounded-xl border border-border-default bg-white">
                                <div className="flex min-h-12 items-center gap-2 px-3">
                                    {handle}
                                    <strong className="min-w-0 truncate text-body-sm text-text-primary">
                                        {group.optionGroupName}
                                    </strong>
                                    <Badge
                                        variant={
                                            group.required
                                                ? "primary"
                                                : "neutral"
                                        }
                                    >
                                        {optionRuleLabel(group)}
                                    </Badge>
                                    <button
                                        type="button"
                                        disabled={disabled}
                                        onClick={() =>
                                            open({
                                                kind: "group",
                                                group,
                                                isNew: false,
                                            })
                                        }
                                        aria-label={`${group.optionGroupName} 수정`}
                                        className="ml-auto min-h-11 shrink-0 px-1 text-label font-bold text-primary"
                                    >
                                        수정
                                    </button>
                                </div>
                                <ul>
                                    {group.options.map((option) => {
                                        const saved = option.menuOptionId > 0;
                                        const soldOut = soldOutIds.has(
                                            option.menuOptionId,
                                        );
                                        return (
                                            <li
                                                key={option.menuOptionId}
                                                className="flex min-h-11 items-center gap-2 border-t border-bg-muted px-4"
                                            >
                                                <span
                                                    className={`min-w-0 flex-1 truncate text-label ${soldOut ? "text-text-tertiary" : "text-text-primary"}`}
                                                >
                                                    {option.optionName}
                                                </span>
                                                <span className="shrink-0 text-caption tabular-nums text-text-secondary">
                                                    {option.extraAmount > 0
                                                        ? `+${formatPrice(option.extraAmount)}`
                                                        : "추가 금액 없음"}
                                                </span>
                                                {soldOut && (
                                                    <span className="shrink-0 text-caption text-text-tertiary">
                                                        품절
                                                    </span>
                                                )}
                                                <Switch
                                                    size="small"
                                                    label={`${option.optionName} 판매`}
                                                    checked={!soldOut}
                                                    disabled={!saved}
                                                    onChange={(selling) =>
                                                        onSoldOutChange(
                                                            option.menuOptionId,
                                                            !selling,
                                                        )
                                                    }
                                                />
                                            </li>
                                        );
                                    })}
                                </ul>
                            </div>
                        );
                    }}
                />
            )}
            <Button
                variant="outline"
                size="medium"
                className="w-full"
                disabled={disabled || groups.length >= OPTION_GROUP_MAX}
                onClick={openNew}
            >
                <PlusIcon size={20} />
                옵션 추가
            </Button>
            <p className="text-caption text-text-tertiary">
                {groups.length >= OPTION_GROUP_MAX
                    ? `옵션은 ${OPTION_GROUP_MAX}개까지 만들 수 있어요.`
                    : "옵션 품절은 바로 바뀌고, 나머지는 저장을 눌러야 바뀌어요."}
            </p>
            {editing?.kind === "group" && (
                <OptionGroupDialog
                    group={editing.group}
                    isNew={editing.isNew}
                    otherNames={groups
                        .filter(
                            (g) =>
                                g.menuOptionGroupId !==
                                editing.group.menuOptionGroupId,
                        )
                        .map((g) => g.optionGroupName)}
                    onClose={close}
                    onDone={(done) => {
                        onChange(
                            editing.isNew
                                ? [...groups, done]
                                : groups.map((g) =>
                                      g.menuOptionGroupId ===
                                      done.menuOptionGroupId
                                          ? done
                                          : g,
                                  ),
                        );
                        close();
                    }}
                    onDelete={() => {
                        onChange(
                            groups.filter(
                                (g) =>
                                    g.menuOptionGroupId !==
                                    editing.group.menuOptionGroupId,
                            ),
                        );
                        close();
                    }}
                />
            )}
            {editing?.kind === "copy" && (
                <OptionCopyDialog
                    sources={sources}
                    current={groups}
                    onClose={close}
                    onCopy={(copied) => {
                        onChange([...groups, ...copied]);
                        close();
                    }}
                />
            )}
        </section>
    );
}
