"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useOptimistic, useState } from "react";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";
import { useToast } from "@/components/common/Toast";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useOrderSave } from "@/hooks/useOrderSave";
import { useOptimisticToggle } from "@/hooks/useOptimisticToggle";
import { PHOTO_FAILED_MESSAGE, saveWithPhoto } from "@/hooks/usePhotoUpload";
import { ApiError, messageOf } from "@/lib/api/client";
import {
    changeMenuSoldOut,
    createMenu,
    fetchMenuBoard,
    saveMenuCategoryOrder,
    saveMenuOrder,
    updateMenu,
    uploadMenuImage,
} from "@/lib/api/menu";
import {
    applyLayout,
    groupMenus,
    layoutOf,
    moveItem,
    uncategorize,
    upsertMenu,
} from "@/lib/utils/menuOrder";
import type {
    MenuCategory,
    MenuItem,
    MenuOrderGroup,
    MenuSaveRequest,
} from "@/types/menu";
import { CategoryManageDialog } from "./CategoryManageDialog";
import { DeleteMenuDialog } from "./DeleteMenuDialog";
import { MenuEditForm } from "./MenuEditForm";
import { MenuList } from "./MenuList";

const FORM_ID = "owner-menu-panel-form";

/** "메뉴 추가" 버튼의 + 아이콘 — 모바일 위쪽 바와 태블릿·PC 머리 줄 버튼이 같이 쓴다. */
function PlusIcon({ size }: { size: number }) {
    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2.4"
            strokeLinecap="round"
            aria-hidden="true"
        >
            <path d="M12 5v14M5 12h14" />
        </svg>
    );
}

/**
 * 메뉴 관리 화면 본문. "/owner/menu" 경로.
 * 모바일: 목록 + 행마다 판매 스위치, 위쪽 바 + 버튼으로 "/owner/menu/new"로 이동한다.
 * 태블릿·PC: 왼쪽 목록 + 오른쪽 수정·추가 패널. 선택 상태는 "?menuId="로 유지한다(D8).
 * "menuId=new"는 추가 모드를 뜻하는 예약 값이다 — "/owner/menu/new"를 768px 이상에서 열 때도
 * 같은 값으로 보낸다(useDesktopRedirect).
 */
export function MenuPageView() {
    const router = useRouter();
    const searchParams = useSearchParams();
    const menuIdParam = searchParams.get("menuId");
    const { showToast } = useToast();

    // 가게 정보는 사장님 화면 공용 상태에서 받는다 (O1 — 화면마다 따로 조회하지 않는다)
    const {
        store,
        loading: storeLoading,
        error: storeError,
        refresh: refreshStore,
    } = useOwnerStore();
    const storeId = store?.storeId;
    const [menus, setMenus] = useState<MenuItem[]>([]);
    const [categories, setCategories] = useState<MenuCategory[]>([]);
    const [manageOpen, setManageOpen] = useState(false);
    const [menusLoading, setMenusLoading] = useState(true);
    const [menusError, setMenusError] = useState<string | null>(null);
    const [reloadToken, setReloadToken] = useState(0);
    // 가게가 없으면 메뉴를 부르지 않으므로 메뉴 로딩은 기다리지 않는다 (D10)
    const loading = storeLoading || (storeId != null && menusLoading);
    const loadError = storeError ?? menusError;
    // 판매 스위치는 누르는 즉시 바뀐 값을 보여준다(옵티미스틱, F5). 실패하면 menus가 그대로라 자동으로 되돌아간다
    const [optimisticMenus, setOptimisticSoldOut] = useOptimistic(
        menus,
        (state, change: { menuId: number; soldOut: boolean }) =>
            state.map((m) =>
                m.menuId === change.menuId
                    ? { ...m, soldOut: change.soldOut }
                    : m,
            ),
    );

    // 가게가 있어야 메뉴를 가져올 수 있다 — 가게가 확인되면 메뉴 목록을 불러온다 (D10)
    useEffect(() => {
        if (storeId == null) {
            return undefined;
        }
        let active = true;
        fetchMenuBoard()
            .then(([nextMenus, nextCategories]) => {
                if (active) {
                    setMenus(nextMenus);
                    setCategories(nextCategories);
                }
            })
            .catch((err: unknown) => {
                if (active) {
                    setMenusError(
                        messageOf(err, "메뉴 정보를 불러오지 못했어요"),
                    );
                }
            })
            .finally(() => {
                if (active) {
                    setMenusLoading(false);
                }
            });
        return () => {
            active = false;
        };
    }, [storeId, reloadToken]);

    function handleRetry() {
        if (storeError) {
            void refreshStore();
            return;
        }
        setMenusError(null);
        setMenusLoading(true);
        setReloadToken((token) => token + 1);
    }

    /** 화면을 유지한 채 메뉴·카테고리를 다시 불러온다. */
    function reload() {
        setMenusError(null);
        setReloadToken((token) => token + 1);
    }

    const saveOrder = useOrderSave<MenuOrderGroup[]>({
        send: saveMenuOrder,
        apply: (layout) => setMenus((prev) => applyLayout(prev, layout)),
        reload,
    });
    const saveCategoryOrder = useOrderSave<number[]>({
        send: saveMenuCategoryOrder,
        apply: (ids) =>
            setCategories((prev) => {
                const rank = (c: MenuCategory) => {
                    const index = ids.indexOf(c.menuCategoryId);
                    return index < 0 ? ids.length : index;
                };
                return [...prev].sort((a, b) => rank(a) - rank(b));
            }),
        reload,
    });
    const groups = groupMenus(optimisticMenus, categories);

    function handleMenuMove(
        menuId: number,
        toKey: number | null,
        index: number,
    ) {
        saveOrder(
            layoutOf(groups),
            layoutOf(moveItem(groups, menuId, toKey, index)),
        );
    }

    function handleCategoryMove(menuCategoryId: number, index: number) {
        const before = categories.map((c) => c.menuCategoryId);
        const next = before.filter((id) => id !== menuCategoryId);
        next.splice(index, 0, menuCategoryId);
        saveCategoryOrder(before, next);
    }

    const selectedMenu =
        menuIdParam && menuIdParam !== "new"
            ? (optimisticMenus.find((m) => String(m.menuId) === menuIdParam) ??
              null)
            : null;
    const panelMode: "add" | "edit" | "none" =
        menuIdParam === "new" ? "add" : selectedMenu ? "edit" : "none";

    const [deleteOpen, setDeleteOpen] = useState(false);
    const saveAction = useAsyncAction();
    const toggle = useOptimisticToggle();

    function handleSoldOutChange(menu: MenuItem, soldOut: boolean) {
        toggle(
            menu.menuId,
            () => setOptimisticSoldOut({ menuId: menu.menuId, soldOut }),
            async () => {
                const result = await changeMenuSoldOut(menu.menuId, soldOut);
                // 순서 저장과 겹쳐도 화면의 배치는 그대로 두고 품절 여부만 반영한다
                setMenus((prev) =>
                    prev.map((m) =>
                        m.menuId === result.menuId
                            ? { ...m, soldOut: result.soldOut }
                            : m,
                    ),
                );
            },
            "품절 상태를 바꾸지 못했어요",
        );
    }

    async function handleFormSubmit(
        request: MenuSaveRequest,
        photo: File | null,
    ) {
        try {
            const outcome = await saveAction.run(() =>
                saveWithPhoto(
                    () =>
                        panelMode === "add"
                            ? createMenu(request)
                            : updateMenu(
                                  (selectedMenu as MenuItem).menuId,
                                  request,
                              ),
                    photo,
                    (menu, file) => uploadMenuImage(menu.menuId, file),
                ),
            );
            if (!outcome) {
                return;
            }
            const { saved, photoFailed } = outcome;
            setMenus((prev) => upsertMenu(prev, saved));
            showToast(
                photoFailed
                    ? { variant: "error", message: PHOTO_FAILED_MESSAGE }
                    : { variant: "success", message: "메뉴를 저장했어요" },
            );
            // 추가 직후에는 같은 패널을 그대로 수정 모드로 전환한다 (D4)
            router.replace(`/owner/menu?menuId=${saved.menuId}`);
        } catch (err) {
            // 다른 오류에서는 다시 부르지 않는다 — 조회까지 실패하면 입력하던 폼이 사라진다
            if (
                err instanceof ApiError &&
                err.code === "MENU_CATEGORY_NOT_FOUND"
            ) {
                reload();
            }
            showToast({
                variant: "error",
                message: messageOf(err, "저장하지 못했어요"),
            });
        }
    }

    function handleDeleted(menuId: number) {
        setMenus((prev) => prev.filter((m) => m.menuId !== menuId));
        setDeleteOpen(false);
        router.replace("/owner/menu");
    }

    // 모바일 위쪽 바 + 버튼. router는 안정적인 참조라 의존성에 넣어도 매 렌더 새로 만들지 않는다
    const addAction = useMemo(
        () =>
            store ? (
                <button
                    type="button"
                    aria-label="메뉴 추가"
                    onClick={() => router.push("/owner/menu/new")}
                    className="flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-primary"
                >
                    <PlusIcon size={24} />
                </button>
            ) : undefined,
        [store, router],
    );
    useMobileTopBar({ action: addAction });

    if (loading) {
        return (
            <>
                <PageHeader title="메뉴 관리" />
                <PageBody>
                    <SkeletonGroup
                        label="메뉴 목록을 불러오는 중이에요"
                        className="flex flex-col gap-2"
                    >
                        {[0, 1, 2, 3].map((row) => (
                            <div
                                key={row}
                                className="flex items-center gap-3 rounded-lg border border-border-default p-3"
                            >
                                <Skeleton className="size-14" />
                                <div className="flex min-w-0 flex-1 flex-col gap-2">
                                    <Skeleton className="h-4 w-1/2" />
                                    <Skeleton className="h-3 w-1/4" />
                                </div>
                                <Skeleton className="h-8 w-14 rounded-full" />
                            </div>
                        ))}
                    </SkeletonGroup>
                </PageBody>
            </>
        );
    }

    return (
        <>
            <PageHeader
                title="메뉴 관리"
                actions={
                    store ? (
                        <div className="flex shrink-0 gap-2">
                            <Button
                                variant="outline"
                                size="medium"
                                onClick={() => setManageOpen(true)}
                            >
                                카테고리 관리
                            </Button>
                            <Button
                                variant="primary"
                                size="medium"
                                data-leave=""
                                onClick={() =>
                                    router.push("/owner/menu?menuId=new")
                                }
                            >
                                <PlusIcon size={20} />
                                메뉴 추가
                            </Button>
                        </div>
                    ) : undefined
                }
            />
            <PageBody>
                <div className="flex flex-col gap-3">
                    {loadError && (
                        <NoticeBox
                            variant="warn"
                            title="메뉴 정보를 불러오지 못했어요"
                            description={loadError}
                            action={
                                <Button
                                    variant="warning"
                                    size="medium"
                                    onClick={handleRetry}
                                >
                                    다시 시도
                                </Button>
                            }
                        />
                    )}
                    {!store && !loadError && (
                        <NoticeBox
                            variant="info"
                            title="가게 정보를 먼저 저장해 주세요"
                            description="가게를 등록해야 메뉴를 추가할 수 있어요."
                        />
                    )}
                    {!store && !loadError && (
                        <Link
                            href="/owner/store"
                            className="self-start text-label font-bold text-primary underline"
                        >
                            가게 관리로 이동
                        </Link>
                    )}
                    {store && !loadError && (
                        <>
                            <div className="flex items-center gap-3 md:hidden">
                                <p className="flex-1 text-caption text-text-tertiary">
                                    메뉴를 누르면 수정해요. 손잡이를 끌면 순서가
                                    바뀌어요
                                </p>
                                <Button
                                    variant="outline"
                                    size="medium"
                                    className="shrink-0"
                                    onClick={() => setManageOpen(true)}
                                >
                                    카테고리 관리
                                </Button>
                            </div>
                            <div className="md:grid md:grid-cols-[6fr_5fr] md:items-start md:gap-4">
                                {groups.length === 0 ? (
                                    <p className="text-body-sm text-text-secondary">
                                        아직 메뉴가 없어요. 메뉴를 추가해
                                        주세요.
                                    </p>
                                ) : (
                                    <MenuList
                                        groups={groups}
                                        items={optimisticMenus}
                                        selectedMenuId={
                                            selectedMenu?.menuId ?? null
                                        }
                                        onSelect={(menu) =>
                                            // 모바일은 패널이 안 보이므로 별도 수정 화면으로, 태블릿·PC는 패널 선택(쿼리)으로 보낸다 (D8)
                                            router.push(
                                                window.matchMedia(
                                                    "(min-width: 768px)",
                                                ).matches
                                                    ? `/owner/menu?menuId=${menu.menuId}`
                                                    : `/owner/menu/${menu.menuId}`,
                                            )
                                        }
                                        onSoldOutChange={handleSoldOutChange}
                                        onMove={handleMenuMove}
                                    />
                                )}
                                <section
                                    aria-label={
                                        panelMode === "add"
                                            ? "메뉴 추가"
                                            : "메뉴 수정"
                                    }
                                    className="mt-3 hidden flex-col gap-4 rounded-xl border border-border-default p-5 md:mt-0 md:flex"
                                >
                                    <h2 className="text-subheading font-bold text-text-primary">
                                        {panelMode === "add"
                                            ? "메뉴 추가"
                                            : panelMode === "edit"
                                              ? "메뉴 수정"
                                              : "메뉴 선택"}
                                    </h2>
                                    {panelMode === "none" ? (
                                        <p className="text-body-sm text-text-secondary">
                                            왼쪽에서 메뉴를 고르거나 메뉴를
                                            추가해 주세요.
                                        </p>
                                    ) : (
                                        <>
                                            <MenuEditForm
                                                key={
                                                    panelMode === "add"
                                                        ? "new"
                                                        : selectedMenu?.menuId
                                                }
                                                formId={FORM_ID}
                                                menu={
                                                    panelMode === "edit"
                                                        ? selectedMenu
                                                        : null
                                                }
                                                categories={categories}
                                                savePending={saveAction.pending}
                                                onSubmit={handleFormSubmit}
                                                onMenuChanged={(updated) =>
                                                    setMenus((prev) =>
                                                        prev.map((m) =>
                                                            m.menuId ===
                                                            updated.menuId
                                                                ? {
                                                                      ...updated,
                                                                      menuCategoryId:
                                                                          m.menuCategoryId,
                                                                  }
                                                                : m,
                                                        ),
                                                    )
                                                }
                                            />
                                            <div className="flex gap-2">
                                                {panelMode === "edit" && (
                                                    <Button
                                                        type="button"
                                                        variant="dangerOutline"
                                                        size="medium"
                                                        onClick={() =>
                                                            setDeleteOpen(true)
                                                        }
                                                    >
                                                        삭제
                                                    </Button>
                                                )}
                                                <Button
                                                    type="submit"
                                                    form={FORM_ID}
                                                    variant="primary"
                                                    size="medium"
                                                    className="flex-1"
                                                    loading={saveAction.pending}
                                                >
                                                    저장
                                                </Button>
                                            </div>
                                        </>
                                    )}
                                </section>
                            </div>
                        </>
                    )}
                </div>
            </PageBody>
            <CategoryManageDialog
                open={manageOpen}
                onClose={() => setManageOpen(false)}
                categories={categories}
                menus={menus}
                onCreated={(category) =>
                    setCategories((prev) => [...prev, category])
                }
                onRenamed={(category) =>
                    setCategories((prev) =>
                        prev.map((c) =>
                            c.menuCategoryId === category.menuCategoryId
                                ? category
                                : c,
                        ),
                    )
                }
                onDeleted={(menuCategoryId) => {
                    setCategories((prev) =>
                        prev.filter((c) => c.menuCategoryId !== menuCategoryId),
                    );
                    setMenus((prev) => uncategorize(prev, menuCategoryId));
                }}
                onMove={handleCategoryMove}
                onStale={reload}
            />
            <DeleteMenuDialog
                open={deleteOpen}
                onClose={() => setDeleteOpen(false)}
                menu={selectedMenu}
                onDeleted={handleDeleted}
            />
        </>
    );
}
