"use client";

import { useOptimistic, useState, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { DragSortList } from "@/components/common/DragSortList";
import { ListState } from "@/components/common/ListState";
import { NameDialog } from "@/components/common/NameDialog";
import { PlusIcon } from "@/components/common/PlusIcon";
import { Switch } from "@/components/common/Switch";
import { useLoad } from "@/hooks/useLoad";
import { useOptimisticToggle } from "@/hooks/useOptimisticToggle";
import {
    createCode,
    fetchCodes,
    reorderCodes,
    updateCode,
} from "@/lib/api/code";
import type { CodeGroup, CodeItem } from "@/types/code";

interface CodeItemsProps {
    group: CodeGroup;
    /** 묶음 이름과 "항목 추가" 버튼이 있는 머리 줄. 모바일 화면은 위쪽 바가 대신한다. */
    showHeader?: boolean;
    adding: boolean;
    onAddingChange: (adding: boolean) => void;
    onCreated?: () => void;
}

/** 묶음 하나의 항목 목록. 순서·사용 여부는 바로 저장하고, 추가·이름 변경은 대화상자에서 저장한다. */
export function CodeItems(props: CodeItemsProps) {
    const { groupCode } = props.group;
    const { data, error, loadCount, reload } = useLoad(
        groupCode,
        () => fetchCodes(groupCode),
        "항목을 불러오지 못했어요",
    );
    return (
        <ListState
            error={error}
            loading={!data}
            loadingLabel="항목을 불러오는 중이에요"
            empty={false}
            emptyText=""
        >
            {data && (
                <ItemList
                    key={loadCount}
                    {...props}
                    initial={data}
                    reload={reload}
                />
            )}
        </ListState>
    );
}

function ItemList({
    group,
    showHeader,
    adding,
    onAddingChange,
    onCreated,
    initial,
    reload,
}: CodeItemsProps & { initial: CodeItem[]; reload: () => void }) {
    const { groupCode, groupName } = group;
    const [items, setItems] = useState(initial);
    const [shown, applyShown] = useOptimistic(
        items,
        (list, change: (list: CodeItem[]) => CodeItem[]) => change(list),
    );
    const toggle = useOptimisticToggle();
    const [renaming, setRenaming] = useState<CodeItem | null>(null);

    const byCode = new Map(shown.map((item) => [item.code, item]));
    const replace = (saved: CodeItem) => (list: CodeItem[]) =>
        list.map((item) => (item.code === saved.code ? saved : item));

    function changeUse(item: CodeItem, use: boolean) {
        toggle(
            item.code,
            () => applyShown(replace({ ...item, use })),
            async () => {
                const saved = await updateCode(groupCode, item.code, { use });
                setItems(replace(saved));
            },
            "사용 여부를 바꾸지 못했어요",
        );
    }

    function move(code: string, index: number) {
        const codes = shown.map((item) => item.code).filter((c) => c !== code);
        codes.splice(index, 0, code);
        const order = (list: CodeItem[]) =>
            [...list].sort(
                (a, b) => codes.indexOf(a.code) - codes.indexOf(b.code),
            );
        toggle(
            "order",
            () => applyShown(order),
            async () => {
                try {
                    setItems(await reorderCodes(groupCode, codes));
                } catch (err) {
                    // 그사이 항목이 바뀌었을 수 있어 다시 불러온다
                    reload();
                    throw err;
                }
            },
            "순서를 바꾸지 못했어요",
        );
    }

    function renderRow(code: string, handle: ReactNode) {
        const item = byCode.get(code);
        if (!item) {
            return null;
        }
        return (
            <div className="flex min-h-15 items-center gap-2 py-2 pr-2 pl-4 lg:gap-3">
                {handle}
                <div className="flex min-w-0 flex-1 flex-col break-all">
                    <span
                        className={`text-body-sm font-medium ${item.use ? "text-text-primary" : "text-text-tertiary"}`}
                    >
                        {item.codeName}
                    </span>
                    <span className="text-caption text-text-tertiary">
                        {item.code}
                    </span>
                </div>
                <span className="shrink-0 text-caption text-text-tertiary">
                    {item.use ? "사용" : "사용 안 함"}
                </span>
                <Switch
                    size="small"
                    checked={item.use}
                    onChange={(use) => changeUse(item, use)}
                    label={`${item.codeName} 사용`}
                />
                <button
                    type="button"
                    aria-label={`${item.codeName} 이름 변경`}
                    onClick={() => setRenaming(item)}
                    className="min-h-11 shrink-0 px-2 text-label font-bold whitespace-nowrap text-primary"
                >
                    <span className="lg:hidden">변경</span>
                    <span className="hidden lg:inline">이름 변경</span>
                </button>
            </div>
        );
    }

    return (
        <div className="flex flex-col gap-3">
            <section
                aria-label={`${groupName} 항목`}
                className="rounded-xl border border-border-default"
            >
                {showHeader && (
                    <div className="flex items-center justify-between gap-3 border-b border-bg-muted py-2 pr-4 pl-4">
                        <h2 className="text-subheading font-bold text-text-primary">
                            {groupName}
                        </h2>
                        <Button
                            variant="outline"
                            size="medium"
                            onClick={() => onAddingChange(true)}
                        >
                            <PlusIcon size={18} />
                            항목 추가
                        </Button>
                    </div>
                )}
                <DragSortList
                    divided
                    groups={[
                        {
                            key: null,
                            name: "",
                            ids: shown.map((item) => item.code),
                        },
                    ]}
                    nameOf={(code) => byCode.get(code)?.codeName ?? code}
                    renderRow={renderRow}
                    onMove={(code, _, index) => move(code, index)}
                />
            </section>
            <p className="text-caption break-keep text-text-tertiary">
                사용하지 않는 항목은 새로 고를 수 없어요.{" "}
                {groupCode === "STORE_CATEGORY"
                    ? "이미 고른 가게"
                    : "지난 주문"}
                에는 이름이 그대로 보여요.
            </p>
            {adding && (
                <NameDialog
                    title={`${groupName} 항목 추가`}
                    withCode
                    submitLabel="추가"
                    onClose={() => onAddingChange(false)}
                    onSubmit={async (codeName, code) => {
                        const created = await createCode(
                            groupCode,
                            code,
                            codeName,
                        );
                        setItems((list) => [...list, created]);
                        onCreated?.();
                    }}
                />
            )}
            {renaming && (
                <NameDialog
                    title={`${groupName} 이름 변경`}
                    initialName={renaming.codeName}
                    submitLabel="저장"
                    onClose={() => setRenaming(null)}
                    onSubmit={async (codeName) => {
                        const saved = await updateCode(
                            groupCode,
                            renaming.code,
                            { codeName },
                        );
                        setItems(replace(saved));
                    }}
                />
            )}
        </div>
    );
}
