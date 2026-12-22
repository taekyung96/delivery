"use client";

import { useState, type FormEvent, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { Dialog } from "@/components/common/Dialog";
import { FIELD_CLASS } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError, messageOf } from "@/lib/api/client";
import {
    createMenuCategory,
    deleteMenuCategory,
    renameMenuCategory,
} from "@/lib/api/menu";
import type { MenuCategory, MenuItem } from "@/types/menu";
import { DragSortList } from "@/components/common/DragSortList";

const NAME_MAX_LENGTH = 20;
const NAME_ERROR = "카테고리 이름은 1~20자로 입력해 주세요";

/** 줄 오른쪽의 아이콘 버튼. */
function IconButton({
    label,
    className,
    onClick,
    path,
}: {
    label: string;
    className: string;
    onClick: () => void;
    path: string;
}) {
    return (
        <button
            type="button"
            aria-label={label}
            onClick={onClick}
            className={`flex size-11 shrink-0 items-center justify-center rounded-sm ${className}`}
        >
            <svg
                width="20"
                height="20"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
                aria-hidden="true"
            >
                <path d={path} />
            </svg>
        </button>
    );
}

interface NameFormProps {
    label: string;
    initialName: string;
    placeholder?: string;
    submitLabel: string;
    submitVariant: "primary" | "outline";
    autoFocus?: boolean;
    pending: boolean;
    /** 앞뒤 공백을 지운 이름을 받는다. 실패하면 던진 오류 문구를 입력칸 아래에 보여준다. */
    onSubmit: (name: string) => Promise<void>;
    children?: ReactNode;
}

/** 이름 입력칸 + 버튼. 추가와 이름 바꾸기가 같이 쓴다. */
function NameForm({
    label,
    initialName,
    placeholder,
    submitLabel,
    submitVariant,
    autoFocus,
    pending,
    onSubmit,
    children,
}: NameFormProps) {
    const [name, setName] = useState(initialName);
    const [error, setError] = useState<string | null>(null);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const trimmed = name.trim();
        if (!trimmed) {
            setError(NAME_ERROR);
            return;
        }
        setError(null);
        try {
            await onSubmit(trimmed);
            setName(initialName);
        } catch (err) {
            setError(messageOf(err, "저장하지 못했어요"));
        }
    }

    return (
        <form
            onSubmit={handleSubmit}
            noValidate
            className="flex min-w-0 flex-1 flex-col gap-1"
        >
            <div className="flex items-center gap-2">
                {children}
                <input
                    aria-label={label}
                    aria-invalid={error ? true : undefined}
                    value={name}
                    onChange={(event) => setName(event.target.value)}
                    placeholder={placeholder}
                    maxLength={NAME_MAX_LENGTH}
                    autoFocus={autoFocus}
                    className={`${FIELD_CLASS} min-w-0 flex-1 ${error ? "border-danger" : "border-border-default"}`}
                />
                <Button
                    type="submit"
                    variant={submitVariant}
                    size="medium"
                    className="shrink-0"
                    loading={pending}
                >
                    {submitLabel}
                </Button>
            </div>
            {error && (
                <p role="alert" className="text-caption text-danger-text">
                    {error}
                </p>
            )}
        </form>
    );
}

interface CategoryManageDialogProps {
    open: boolean;
    onClose: () => void;
    categories: MenuCategory[];
    menus: MenuItem[];
    onCreated: (category: MenuCategory) => void;
    onRenamed: (category: MenuCategory) => void;
    onDeleted: (menuCategoryId: number) => void;
    onMove: (menuCategoryId: number, index: number) => void;
    /** 다른 곳에서 지워진 카테고리를 고치려 했을 때 다시 불러온다. */
    onStale: () => void;
}

/**
 * 카테고리 추가·이름 바꾸기·삭제·순서 (시안 OwnerMenuCategoryManage·OwnerMenuCategoryDelete).
 * 삭제 확인을 띄우는 동안 관리 창은 숨기고, 끝나면 다시 보여준다.
 */
export function CategoryManageDialog({
    open,
    onClose,
    categories,
    menus,
    onCreated,
    onRenamed,
    onDeleted,
    onMove,
    onStale,
}: CategoryManageDialogProps) {
    // 이름은 한 번에 하나만 고친다
    const [editingId, setEditingId] = useState<number | null>(null);
    const [deleting, setDeleting] = useState<MenuCategory | null>(null);
    const [dragging, setDragging] = useState(false);
    const action = useAsyncAction();

    const byId = new Map(categories.map((c) => [c.menuCategoryId, c]));
    const countOf = (id: number) =>
        menus.filter((m) => m.menuCategoryId === id).length;

    function close() {
        setEditingId(null);
        onClose();
    }

    function renderRow(id: number, handle: ReactNode) {
        const category = byId.get(id);
        if (!category) {
            return null;
        }
        const name = category.menuCategoryName;
        return (
            <div className="flex min-h-14 items-center gap-2 rounded-md border border-border-default bg-white py-1 pr-1 pl-3">
                {editingId === id ? (
                    <NameForm
                        label={`${name} 이름`}
                        initialName={name}
                        submitLabel="저장"
                        submitVariant="primary"
                        autoFocus
                        pending={action.pending}
                        onSubmit={async (next) => {
                            try {
                                const saved = await action.run(() =>
                                    renameMenuCategory(id, next),
                                );
                                if (saved) {
                                    onRenamed(saved);
                                    setEditingId(null);
                                }
                            } catch (err) {
                                if (
                                    err instanceof ApiError &&
                                    err.code === "MENU_CATEGORY_NOT_FOUND"
                                ) {
                                    onStale();
                                }
                                throw err;
                            }
                        }}
                    >
                        {handle}
                    </NameForm>
                ) : (
                    <>
                        {handle}
                        <span className="min-w-0 flex-1 text-body-sm font-bold break-all text-text-primary">
                            {name}{" "}
                            <span className="text-caption font-medium text-text-tertiary">
                                메뉴 {countOf(id)}개
                            </span>
                        </span>
                        <IconButton
                            label={`${name} 이름 바꾸기`}
                            className="text-text-secondary"
                            onClick={() => setEditingId(id)}
                            path="M4 20h4L19 9l-4-4L4 16v4zM13.5 6.5l4 4"
                        />
                        <IconButton
                            label={`${name} 삭제`}
                            className="text-danger-text"
                            onClick={() => setDeleting(category)}
                            path="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5"
                        />
                    </>
                )}
            </div>
        );
    }

    return (
        <>
            <Dialog
                open={open && !deleting}
                onClose={close}
                closeDisabled={dragging}
                title="카테고리 관리"
            >
                <p className="-mt-3 text-label text-text-secondary">
                    손잡이를 끌어 순서를 바꿔요. 손님에게도 이 순서로 보여요.
                </p>
                {categories.length > 0 && (
                    <DragSortList
                        groups={[
                            {
                                key: null,
                                name: "",
                                ids: categories.map((c) => c.menuCategoryId),
                            },
                        ]}
                        nameOf={(id) =>
                            byId.get(id)?.menuCategoryName ?? "카테고리"
                        }
                        renderRow={renderRow}
                        onMove={(id, _, index) => onMove(id, index)}
                        onDraggingChange={setDragging}
                    />
                )}
                <NameForm
                    label="새 카테고리 이름"
                    initialName=""
                    placeholder="예: 음료"
                    submitLabel="추가"
                    submitVariant="outline"
                    pending={action.pending}
                    onSubmit={async (name) => {
                        const created = await action.run(() =>
                            createMenuCategory(name),
                        );
                        if (created) {
                            onCreated(created);
                        }
                    }}
                />
                <div className="flex justify-end">
                    <Button variant="secondary" size="medium" onClick={close}>
                        닫기
                    </Button>
                </div>
            </Dialog>
            <ConfirmDialog
                open={open && deleting !== null}
                onClose={() => setDeleting(null)}
                title={`${deleting?.menuCategoryName} 카테고리를 삭제할까요?`}
                confirmLabel="삭제하기"
                errorMessage="삭제하지 못했어요"
                onConfirm={async () => {
                    if (!deleting) {
                        return;
                    }
                    await deleteMenuCategory(deleting.menuCategoryId);
                    onDeleted(deleting.menuCategoryId);
                    setDeleting(null);
                }}
            >
                <p className="text-body-sm text-text-secondary">
                    메뉴는 지워지지 않아요.
                    {deleting &&
                        countOf(deleting.menuCategoryId) > 0 &&
                        ` 이 카테고리의 메뉴 ${countOf(deleting.menuCategoryId)}개는 분류 없음으로 옮겨져요.`}
                </p>
            </ConfirmDialog>
        </>
    );
}
