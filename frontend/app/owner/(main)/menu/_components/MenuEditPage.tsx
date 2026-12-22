"use client";

import { useRouter } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PageLoading } from "@/components/common/PageLoading";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useDesktopRedirect } from "@/hooks/useDesktopRedirect";
import { useMenuSwitches } from "@/hooks/useMenuSwitches";
import { PHOTO_FAILED_MESSAGE, saveWithPhoto } from "@/hooks/usePhotoUpload";
import { ApiError, messageOf } from "@/lib/api/client";
import {
    createMenu,
    fetchMenuBoard,
    updateMenu,
    uploadMenuImage,
} from "@/lib/api/menu";
import { upsertMenu } from "@/lib/utils/menuOrder";
import type { MenuCategory, MenuItem, MenuSaveRequest } from "@/types/menu";
import { DeleteMenuDialog } from "./DeleteMenuDialog";
import { MenuEditForm } from "./MenuEditForm";

const FORM_ID = "owner-menu-mobile-form";

interface MenuEditPageProps {
    mode: "add" | "edit";
    /** mode가 "edit"일 때만 쓴다. */
    menuId?: number;
}

/**
 * 메뉴 추가·수정 화면 (모바일 전용 경로, D8). "/owner/menu/new"·"/owner/menu/{menuId}".
 * 768px 이상이면 같은 역할을 하는 "/owner/menu" 오른쪽 패널로 보낸다(useDesktopRedirect).
 * 저장하면 목록 화면으로 돌아간다(시안 OwnerMobileMenuEdit의 저장 링크와 같은 동작).
 */
export function MenuEditPage({ mode, menuId }: MenuEditPageProps) {
    const router = useRouter();
    const { showToast } = useToast();
    // 이 화면 아래 저장 바가 고정돼 있어 토스트를 그 위로 띄운다 (F2 bottomOffset)
    useToastBottomOffset(true);
    useDesktopRedirect(
        mode === "add"
            ? "/owner/menu?menuId=new"
            : `/owner/menu?menuId=${menuId}`,
    );

    const [menus, setMenus] = useState<MenuItem[] | null>(null);
    const [categories, setCategories] = useState<MenuCategory[]>([]);
    // 저장 때 카테고리나 옵션이 바뀌었으면 다시 불러온다
    const [reloadToken, setReloadToken] = useState(0);
    const [loadError, setLoadError] = useState<string | null>(null);

    useEffect(() => {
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
                    setLoadError(
                        messageOf(err, "메뉴 정보를 불러오지 못했어요"),
                    );
                }
            });
        return () => {
            active = false;
        };
    }, [reloadToken]);

    const switches = useMenuSwitches(menus ?? [], (update) =>
        setMenus((prev) => prev && update(prev)),
    );
    const menu =
        mode === "edit"
            ? (switches.menus.find((m) => m.menuId === menuId) ?? null)
            : null;

    const saveAction = useAsyncAction();
    const [deleteOpen, setDeleteOpen] = useState(false);
    // 이 화면은 떠나도 상태가 남는다(Activity). 추가를 마치면 key를 바꿔 다음 추가를 빈 폼으로 시작한다
    const [formKey, setFormKey] = useState(0);

    async function handleSubmit(request: MenuSaveRequest, photo: File | null) {
        try {
            const outcome = await saveAction.run(() =>
                saveWithPhoto(
                    () =>
                        mode === "add"
                            ? createMenu(request)
                            : updateMenu(menuId as number, request),
                    photo,
                    (menu, file) => uploadMenuImage(menu.menuId, file),
                ),
            );
            if (!outcome) {
                return;
            }
            const { saved, photoFailed } = outcome;
            if (mode === "add") {
                setFormKey((key) => key + 1);
            }
            // 돌아왔을 때 옛 값이 보이지 않게 저장 결과를 바로 반영한다
            setMenus((prev) => prev && upsertMenu(prev, saved));
            showToast(
                photoFailed
                    ? { variant: "error", message: PHOTO_FAILED_MESSAGE }
                    : { variant: "success", message: "메뉴를 저장했어요" },
            );
            // 사진만 실패하면 방금 저장한 메뉴의 수정 화면에서 다시 고르게 한다
            if (photoFailed) {
                router.replace(`/owner/menu/${saved.menuId}`);
            } else {
                router.push("/owner/menu");
            }
        } catch (err) {
            if (
                err instanceof ApiError &&
                (err.code === "MENU_CATEGORY_NOT_FOUND" ||
                    err.code === "MENU_LIST_CHANGED")
            ) {
                setReloadToken((token) => token + 1);
            }
            showToast({
                variant: "error",
                message: messageOf(err, "저장하지 못했어요"),
            });
        }
    }

    function handleDeleted() {
        router.push("/owner/menu");
    }

    // mode는 화면이 떠 있는 동안 바뀌지 않아 의존성에서 빼도 안전하다(JSX 참조 고정용 useMemo)
    const deleteAction = useMemo(
        () =>
            mode === "edit" ? (
                <button
                    type="button"
                    onClick={() => setDeleteOpen(true)}
                    className="flex h-11 shrink-0 items-center px-3 text-label font-bold text-danger-text"
                >
                    삭제
                </button>
            ) : undefined,
        [mode],
    );
    useMobileTopBar({
        backHref: "/owner/menu",
        title: mode === "add" ? "메뉴 추가" : "메뉴 수정",
        action: deleteAction,
    });

    if (mode === "edit" && menus && !menu) {
        return (
            <PageBody>
                <NoticeBox
                    variant="warn"
                    title="메뉴를 찾을 수 없어요"
                    description="삭제됐거나 잘못된 주소예요."
                />
            </PageBody>
        );
    }

    if (mode === "edit" && !menus && !loadError) {
        return (
            <PageBody>
                <PageLoading message="불러오는 중이에요" />
            </PageBody>
        );
    }

    return (
        <div className="flex flex-1 flex-col">
            <PageBody>
                {loadError && (
                    <NoticeBox
                        variant="warn"
                        title="메뉴 정보를 불러오지 못했어요"
                        description={loadError}
                    />
                )}
                <MenuEditForm
                    key={formKey}
                    formId={FORM_ID}
                    menu={menu}
                    categories={categories}
                    menus={switches.menus}
                    onOptionSoldOutChange={switches.changeOptionSoldOut}
                    savePending={saveAction.pending}
                    onSubmit={handleSubmit}
                    onImageChanged={switches.changeImage}
                    onSoldOutChange={switches.changeSoldOut}
                    onSignatureChange={switches.changeSignature}
                    signatureCount={
                        switches.menus.filter((m) => m.signature).length
                    }
                />
            </PageBody>
            <div className="sticky bottom-0 border-t border-border-default bg-white px-4 pt-3 pb-6">
                <Button
                    type="submit"
                    form={FORM_ID}
                    variant="primary"
                    size="large"
                    className="w-full"
                    loading={saveAction.pending}
                >
                    저장
                </Button>
            </div>
            <DeleteMenuDialog
                open={deleteOpen}
                onClose={() => setDeleteOpen(false)}
                menu={menu}
                onDeleted={handleDeleted}
            />
        </div>
    );
}
