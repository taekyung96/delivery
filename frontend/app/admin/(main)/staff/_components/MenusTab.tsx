"use client";

import { useState, type ReactNode } from "react";
import { DragSortList } from "@/components/common/DragSortList";
import { LockIcon } from "@/components/common/LockIcon";
import { ListState } from "@/components/common/ListState";
import { NameDialog } from "@/components/common/NameDialog";
import { Switch } from "@/components/common/Switch";
import { useToast } from "@/components/common/Toast";
import { useAdminMenu } from "@/components/layout/AdminMenuContext";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import {
    fetchAdminMenus,
    renameAdminMenuGroup,
    reorderAdminMenus,
    updateAdminMenu,
} from "@/lib/api/adminStaff";
import { messageOf } from "@/lib/api/client";
import type { AdminMenuGroup } from "@/types/adminStaff";
import { StaffFrame } from "./StaffFrame";

const NAME_HINT =
    "20자까지 쓸 수 있어요. 왼쪽 메뉴와 화면 제목이 함께 바뀌어요.";

/** id를 index 자리로 옮긴 새 배열. index는 옮기는 항목을 뺀 목록 기준이다. */
function moved<T>(ids: T[], id: T, index: number): T[] {
    const next = ids.filter((other) => other !== id);
    next.splice(index, 0, id);
    return next;
}

/** 왼쪽 메뉴의 묶음·메뉴 이름, 순서, 사용 여부 (마스터 전용). 바꾸면 바로 저장한다. */
export function MenusTab() {
    const { data, error, loadCount, reload } = useLoad(
        "menus",
        fetchAdminMenus,
        "메뉴를 불러오지 못했어요",
    );
    return (
        <StaffFrame tab="menus">
            <div className="flex max-w-180 flex-col gap-3">
                <p className="text-caption break-keep text-text-tertiary">
                    손잡이를 끌면 순서가 바뀌고, 왼쪽 메뉴에 바로 적용돼요.
                    숨기면 마스터를 포함해 아무에게도 보이지 않아요.
                </p>
                <ListState
                    error={data ? null : error}
                    loading={!data}
                    loadingLabel="메뉴를 불러오는 중이에요"
                    empty={false}
                    emptyText=""
                >
                    {data && (
                        <MenuGroups
                            key={loadCount}
                            initial={data}
                            reload={reload}
                        />
                    )}
                </ListState>
            </div>
        </StaffFrame>
    );
}

function MenuGroups({
    initial,
    reload,
}: {
    initial: AdminMenuGroup[];
    reload: () => void;
}) {
    const reloadMyMenu = useAdminMenu().reload;
    const [groups, setGroups] = useState(initial);
    const [renaming, setRenaming] = useState<{
        title: string;
        name: string;
        save: (name: string) => Promise<void>;
    } | null>(null);
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    function refresh() {
        reload();
        reloadMyMenu();
    }

    async function save(request: () => Promise<void>) {
        try {
            await run(request);
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "저장하지 못했어요"),
            });
        }
        // 실패해도 다시 불러와 서버의 값으로 맞춘다
        refresh();
    }

    function reorder(next: AdminMenuGroup[]) {
        if (pending) {
            return;
        }
        setGroups(next);
        save(() =>
            reorderAdminMenus(
                next.map((group) => ({
                    groupCode: group.groupCode,
                    menuCodes: group.menus.map((menu) => menu.menuCode),
                })),
            ),
        );
    }

    const renameButton = (
        label: string,
        open: NonNullable<typeof renaming>,
    ) => (
        <button
            type="button"
            aria-label={`${label} 이름 변경`}
            onClick={() => setRenaming(open)}
            className="min-h-11 shrink-0 px-2 text-label font-bold whitespace-nowrap text-primary"
        >
            <span className="lg:hidden">변경</span>
            <span className="hidden lg:inline">이름 변경</span>
        </button>
    );

    function renderGroup(groupCode: string, handle: ReactNode) {
        const group = groups.find((g) => g.groupCode === groupCode);
        if (!group) {
            return null;
        }
        const nameOf = (code: string) =>
            group.menus.find((menu) => menu.menuCode === code)?.menuName ??
            code;
        return (
            <section
                aria-label={group.groupName}
                className="overflow-hidden rounded-xl border border-border-default bg-white"
            >
                <div className="flex items-center gap-2 border-b border-bg-muted bg-bg-subtle py-1 pr-2 pl-4">
                    {handle}
                    <h2 className="min-w-0 flex-1 text-label font-bold break-all text-text-secondary">
                        {group.groupName}
                    </h2>
                    {renameButton(group.groupName, {
                        title: "묶음 이름 바꾸기",
                        name: group.groupName,
                        save: (name) => renameAdminMenuGroup(groupCode, name),
                    })}
                </div>
                <DragSortList
                    divided
                    groups={[
                        {
                            key: null,
                            name: "",
                            ids: group.menus.map((menu) => menu.menuCode),
                        },
                    ]}
                    nameOf={nameOf}
                    onMove={(code, _, index) => {
                        const codes = moved(
                            group.menus.map((menu) => menu.menuCode),
                            code,
                            index,
                        );
                        reorder(
                            groups.map((g) =>
                                g === group
                                    ? {
                                          ...g,
                                          menus: codes.map((c) =>
                                              g.menus.find(
                                                  (m) => m.menuCode === c,
                                              )!,
                                          ),
                                      }
                                    : g,
                            ),
                        );
                    }}
                    renderRow={(code, rowHandle) => {
                        const menu = group.menus.find(
                            (m) => m.menuCode === code,
                        );
                        if (!menu) {
                            return null;
                        }
                        return (
                            <div className="flex min-h-15 items-center gap-2 py-2 pr-2 pl-4">
                                {rowHandle}
                                <span
                                    className={`min-w-0 flex-1 text-body-sm font-medium break-all ${menu.used ? "text-text-primary" : "text-text-tertiary"}`}
                                >
                                    {menu.menuName}
                                </span>
                                {menu.hideable ? (
                                    <>
                                        <span className="shrink-0 text-caption text-text-tertiary">
                                            {menu.used ? "사용" : "숨김"}
                                        </span>
                                        <Switch
                                            size="small"
                                            checked={menu.used}
                                            disabled={pending}
                                            label={`${menu.menuName} 사용`}
                                            onChange={(used) =>
                                                save(() =>
                                                    updateAdminMenu(
                                                        menu.menuCode,
                                                        { used },
                                                    ),
                                                )
                                            }
                                        />
                                    </>
                                ) : (
                                    <span className="shrink-0 text-caption text-text-tertiary">
                                        <LockIcon /> 항상 보임
                                    </span>
                                )}
                                {renameButton(menu.menuName, {
                                    title: "메뉴 이름 바꾸기",
                                    name: menu.menuName,
                                    save: (menuName) =>
                                        updateAdminMenu(menu.menuCode, {
                                            menuName,
                                        }),
                                })}
                            </div>
                        );
                    }}
                />
            </section>
        );
    }

    return (
        <>
            <DragSortList
                groups={[
                    {
                        key: null,
                        name: "",
                        ids: groups.map((group) => group.groupCode),
                    },
                ]}
                nameOf={(code) =>
                    groups.find((g) => g.groupCode === code)?.groupName ?? code
                }
                renderRow={renderGroup}
                onMove={(code, _, index) => {
                    const codes = moved(
                        groups.map((group) => group.groupCode),
                        code,
                        index,
                    );
                    reorder(
                        codes.map((c) =>
                            groups.find((g) => g.groupCode === c)!,
                        ),
                    );
                }}
            />
            {renaming && (
                <NameDialog
                    title={renaming.title}
                    initialName={renaming.name}
                    maxLength={20}
                    hint={NAME_HINT}
                    submitLabel="저장"
                    onClose={() => setRenaming(null)}
                    onSubmit={async (name) => {
                        await renaming.save(name);
                        refresh();
                    }}
                />
            )}
        </>
    );
}
