"use client";

import { useEffect, useRef, useState } from "react";
import { AmountField } from "@/components/common/AmountField";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import {
    OPTION_AMOUNT_MAX,
    OPTION_MAX,
    OPTION_NAME_MAX,
    tempOptionId,
} from "@/lib/utils/menuOption";
import type { MenuOptionGroupDraft } from "@/types/menu";
import { DragSortList } from "./DragSortList";
import { PlusIcon } from "./PlusIcon";

/** 입력 중인 선택지. 금액 칸이 비면 null이다. */
interface OptionRow {
    menuOptionId: number;
    optionName: string;
    extraAmount: number | null;
}

interface Errors {
    name?: string;
    options: Record<number, { name?: string; amount?: string }>;
}

/** 서버 검증과 같은 규칙으로 확인한다. */
function validate(
    name: string,
    otherNames: string[],
    rows: OptionRow[],
): Errors {
    const errors: Errors = { options: {} };
    if (!name || name.length > OPTION_NAME_MAX) {
        errors.name = `옵션 이름은 1~${OPTION_NAME_MAX}자로 입력해 주세요`;
    } else if (otherNames.includes(name)) {
        errors.name = "같은 이름의 옵션이 있어요";
    }
    const seen = new Set<string>();
    for (const row of rows) {
        const optionName = row.optionName.trim();
        const error: { name?: string; amount?: string } = {};
        if (!optionName) {
            error.name = "선택지 이름을 입력해 주세요";
        } else if (seen.has(optionName)) {
            error.name = "같은 이름의 선택지가 있어요";
        }
        seen.add(optionName);
        if ((row.extraAmount ?? 0) > OPTION_AMOUNT_MAX) {
            error.amount = "1,000,000원까지예요";
        }
        if (error.name || error.amount) {
            errors.options[row.menuOptionId] = error;
        }
    }
    return errors;
}

interface OptionGroupDialogProps {
    group: MenuOptionGroupDraft;
    isNew: boolean;
    /** 같은 메뉴의 다른 옵션 이름. */
    otherNames: string[];
    onClose: () => void;
    onDone: (group: MenuOptionGroupDraft) => void;
    onDelete: () => void;
}

/** 옵션 그룹 하나를 추가·수정한다. 모바일은 화면 전체, 그 밖에는 대화상자다. */
export function OptionGroupDialog({
    group,
    isNew,
    otherNames,
    onClose,
    onDone,
    onDelete,
}: OptionGroupDialogProps) {
    const [name, setName] = useState(group.optionGroupName);
    const [required, setRequired] = useState(group.required);
    const [maxSelect, setMaxSelect] = useState(group.maxSelectCount);
    const [rows, setRows] = useState<OptionRow[]>(group.options);
    const [errors, setErrors] = useState<Errors>({ options: {} });
    const [dragging, setDragging] = useState(false);
    const bodyRef = useRef<HTMLDivElement>(null);
    // 선택지를 지우면 최대 선택 수도 따라 줄어든다
    const max = Math.max(1, Math.min(maxSelect, rows.length));
    const byId = new Map(rows.map((row) => [row.menuOptionId, row]));

    useEffect(() => {
        bodyRef.current
            ?.querySelector<HTMLInputElement>('[aria-invalid="true"]')
            ?.focus();
    }, [errors]);

    function patch(menuOptionId: number, value: Partial<OptionRow>) {
        setRows((prev) =>
            prev.map((row) =>
                row.menuOptionId === menuOptionId ? { ...row, ...value } : row,
            ),
        );
    }

    function handleDone() {
        const trimmed = name.trim();
        const next = validate(trimmed, otherNames, rows);
        setErrors(next);
        if (next.name || Object.keys(next.options).length > 0) {
            return;
        }
        onDone({
            menuOptionGroupId: group.menuOptionGroupId,
            optionGroupName: trimmed,
            required,
            maxSelectCount: max,
            options: rows.map((row) => ({
                menuOptionId: row.menuOptionId,
                optionName: row.optionName.trim(),
                extraAmount: row.extraAmount ?? 0,
            })),
        });
    }

    const deleteButton = !isNew && (
        <button
            type="button"
            onClick={onDelete}
            className="min-h-11 px-2 text-label font-bold text-danger-text"
        >
            <span className="md:hidden">삭제</span>
            <span className="hidden md:inline">옵션 삭제</span>
        </button>
    );

    return (
        <Dialog
            open
            onClose={onClose}
            closeDisabled={dragging}
            title={isNew ? "옵션 추가" : "옵션 수정"}
            mobileScreen={{ action: deleteButton }}
        >
            <div
                ref={bodyRef}
                className="flex flex-1 flex-col gap-4 overflow-y-auto p-4 md:flex-none md:overflow-visible md:p-0"
            >
                <TextField
                    label="옵션 이름"
                    placeholder="예: 맛"
                    value={name}
                    maxLength={OPTION_NAME_MAX}
                    error={errors.name}
                    onChange={(event) => setName(event.target.value)}
                />
                <div className="flex flex-col gap-2">
                    <span className="text-label font-medium text-text-secondary">
                        꼭 골라야 하나요?
                    </span>
                    <div
                        role="radiogroup"
                        aria-label="꼭 골라야 하나요?"
                        className="flex gap-1 rounded-md bg-bg-muted p-1"
                    >
                        {[
                            [true, "꼭 골라요"] as const,
                            [false, "안 골라도 돼요"] as const,
                        ].map(([value, label]) => (
                            <button
                                key={label}
                                type="button"
                                role="radio"
                                aria-checked={required === value}
                                onClick={() => setRequired(value)}
                                className={`h-11 flex-1 rounded-sm text-body-sm font-bold ${required === value ? "bg-white text-primary shadow-sm" : "text-text-secondary"}`}
                            >
                                {label}
                            </button>
                        ))}
                    </div>
                </div>
                <div className="flex flex-col gap-2">
                    <span className="text-label font-medium text-text-secondary">
                        최대 몇 개까지 고를 수 있나요?
                    </span>
                    <div className="flex h-12 items-center justify-between rounded-md border border-border-default">
                        <button
                            type="button"
                            aria-label="줄이기"
                            disabled={max <= 1}
                            onClick={() => setMaxSelect(max - 1)}
                            className="size-11 text-heading text-text-button-secondary disabled:text-text-placeholder"
                        >
                            −
                        </button>
                        <strong
                            aria-live="polite"
                            className="text-body-sm tabular-nums text-text-primary"
                        >
                            {max}개
                        </strong>
                        <button
                            type="button"
                            aria-label="늘리기"
                            disabled={max >= rows.length}
                            onClick={() => setMaxSelect(max + 1)}
                            className="size-11 text-heading text-text-button-secondary disabled:text-text-placeholder"
                        >
                            +
                        </button>
                    </div>
                </div>
                <div className="flex flex-col gap-2">
                    <div
                        aria-hidden="true"
                        className="flex text-label font-medium text-text-secondary"
                    >
                        <span className="flex-1">선택지</span>
                        <span className="w-38">추가 금액</span>
                    </div>
                    <DragSortList
                        groups={[
                            {
                                key: null,
                                name: "",
                                ids: rows.map((row) => row.menuOptionId),
                            },
                        ]}
                        nameOf={(id) => byId.get(id)?.optionName || "선택지"}
                        onDraggingChange={setDragging}
                        onMove={(id, _key, index) => {
                            const next = rows.filter(
                                (row) => row.menuOptionId !== id,
                            );
                            next.splice(index, 0, byId.get(id)!);
                            setRows(next);
                        }}
                        renderRow={(id, handle) => {
                            const row = byId.get(id);
                            if (!row) {
                                return null;
                            }
                            const error = errors.options[id];
                            const label = row.optionName || "선택지";
                            return (
                                <div className="flex items-start gap-2">
                                    {handle}
                                    <div className="min-w-0 flex-1">
                                        <TextField
                                            compact
                                            label="선택지 이름"
                                            placeholder="예: 매운맛"
                                            className="w-full min-w-0"
                                            value={row.optionName}
                                            maxLength={OPTION_NAME_MAX}
                                            error={error?.name}
                                            onChange={(event) =>
                                                patch(id, {
                                                    optionName:
                                                        event.target.value,
                                                })
                                            }
                                        />
                                    </div>
                                    <div className="w-26 shrink-0">
                                        <AmountField
                                            compact
                                            label={`${label} 추가 금액`}
                                            value={row.extraAmount}
                                            error={error?.amount}
                                            onChange={(extraAmount) =>
                                                patch(id, { extraAmount })
                                            }
                                        />
                                    </div>
                                    <button
                                        type="button"
                                        aria-label={`${label} 삭제`}
                                        disabled={rows.length === 1}
                                        onClick={() =>
                                            setRows((prev) =>
                                                prev.filter(
                                                    (r) =>
                                                        r.menuOptionId !== id,
                                                ),
                                            )
                                        }
                                        className="flex h-11 w-10 shrink-0 items-center justify-center text-danger-text disabled:text-text-placeholder"
                                    >
                                        <svg
                                            viewBox="0 0 24 24"
                                            aria-hidden="true"
                                            className="size-5"
                                            fill="none"
                                            stroke="currentColor"
                                            strokeWidth="2"
                                            strokeLinecap="round"
                                        >
                                            <path d="M6 6l12 12M18 6L6 18" />
                                        </svg>
                                    </button>
                                </div>
                            );
                        }}
                    />
                    <Button
                        variant="outline"
                        size="medium"
                        className="w-full"
                        disabled={rows.length >= OPTION_MAX}
                        onClick={() =>
                            setRows((prev) => [
                                ...prev,
                                {
                                    menuOptionId: tempOptionId(),
                                    optionName: "",
                                    extraAmount: 0,
                                },
                            ])
                        }
                    >
                        <PlusIcon size={20} />
                        선택지 추가
                    </Button>
                </div>
            </div>
            <div className="shrink-0 border-t border-border-default px-4 pt-3 pb-6 md:hidden">
                <Button className="w-full" onClick={handleDone}>
                    완료
                </Button>
            </div>
            <div className="hidden items-center gap-2 md:flex">
                {deleteButton}
                <Button
                    variant="secondary"
                    size="medium"
                    className="ml-auto"
                    onClick={onClose}
                >
                    취소
                </Button>
                <Button size="medium" onClick={handleDone}>
                    완료
                </Button>
            </div>
        </Dialog>
    );
}
