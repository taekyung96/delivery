"use client";

import { useOptimistic, useState, type FormEvent } from "react";
import { AmountField } from "@/components/common/AmountField";
import {
    PhotoHint,
    PhotoPickButton,
} from "@/components/common/PhotoPickButton";
import { PictureFrame } from "@/components/common/PictureFrame";
import { SelectField } from "@/components/common/SelectField";
import { Switch } from "@/components/common/Switch";
import { TextAreaField } from "@/components/common/TextAreaField";
import { TextField } from "@/components/common/TextField";
import { useOptimisticToggle } from "@/hooks/useOptimisticToggle";
import { usePhotoUpload } from "@/hooks/usePhotoUpload";
import { useUnsavedGuard } from "@/hooks/useUnsavedGuard";
import { changeMenuSoldOut, uploadMenuImage } from "@/lib/api/menu";
import type { MenuCategory, MenuItem, MenuSaveRequest } from "@/types/menu";

/** 서버 검증과 같은 범위 (D7). 클라이언트에서 먼저 걸러 불필요한 요청을 줄인다. */
const MENU_PRICE_MAX = 1_000_000;

interface FieldErrors {
    menuName?: string;
    menuDescription?: string;
    menuPrice?: string;
}

/**
 * 메뉴 이름·설명·가격 입력값을 서버 검증과 같은 규칙으로 확인한다 (D7).
 */
function validate(
    menuName: string,
    menuDescription: string,
    menuPrice: number | null,
): FieldErrors {
    const errors: FieldErrors = {};
    const trimmedName = menuName.trim();
    if (trimmedName.length < 1 || trimmedName.length > 50) {
        errors.menuName = "메뉴 이름은 1~50자로 입력해 주세요";
    }
    if (menuDescription.trim().length > 100) {
        errors.menuDescription = "설명은 100자 이하로 입력해 주세요";
    }
    if (menuPrice === null || menuPrice < 0 || menuPrice > MENU_PRICE_MAX) {
        errors.menuPrice = "가격은 0~1,000,000원이에요";
    }
    return errors;
}

interface MenuEditFormProps {
    /** 저장 버튼이 이 폼 밖(부모)에 있을 때 form 속성으로 가리킬 id. */
    formId: string;
    /** 수정 모드일 때 현재 값. 추가 모드면 null — 품절 스위치를 잠그고, 고른 사진은 저장할 때 함께 올린다. */
    menu: MenuItem | null;
    categories: MenuCategory[];
    /** 저장 요청 처리 중 — 입력을 잠근다(부모의 useAsyncAction에서 받는다). */
    savePending: boolean;
    /**
     * 유효성 통과 후 저장 요청(추가·수정 공통). 실제 API 호출·오류 처리는 부모가 맡는다.
     * photo는 추가 모드에서 미리 고른 사진이다.
     */
    onSubmit: (request: MenuSaveRequest, photo: File | null) => void;
    /** 사진 업로드·품절 전환이 성공하면 최신 메뉴 값을 부모(목록)에 알린다. */
    onMenuChanged: (menu: MenuItem) => void;
}

/**
 * 메뉴 추가·수정 입력 폼 (D8). 태블릿·PC 오른쪽 패널, 모바일 추가·수정 화면이 이 컴포넌트
 * 하나를 그대로 쓴다. 저장·삭제 버튼은 화면마다 위치가 달라 이 컴포넌트 밖에 두고,
 * 저장 버튼은 `formId`로 이 폼을 가리켜 제출한다(HTML `form` 속성).
 * 수정 모드의 사진 업로드·품절 전환은 저장 버튼과 무관하게 이 컴포넌트가 직접 즉시 반영한다 (D3·D4).
 */
export function MenuEditForm({
    formId,
    menu,
    categories,
    savePending,
    onSubmit,
    onMenuChanged,
}: MenuEditFormProps) {
    const [menuName, setMenuName] = useState(menu?.menuName ?? "");
    const [menuDescription, setMenuDescription] = useState(
        menu?.menuDescription ?? "",
    );
    const [menuPrice, setMenuPrice] = useState<number | null>(
        menu?.menuPrice ?? null,
    );
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    // undefined면 선택칸을 건드리지 않은 상태 — 목록에서 끌어 옮기면 선택칸도 따라 바뀐다
    const [pickedCategoryId, setPickedCategoryId] = useState<
        number | null | undefined
    >(undefined);
    const savedCategoryId = menu?.menuCategoryId ?? null;
    // 고른 값이 저장됐거나 그 카테고리가 지워졌으면 다시 건드리지 않은 상태로 돌린다
    if (
        pickedCategoryId !== undefined &&
        (pickedCategoryId === savedCategoryId ||
            (pickedCategoryId !== null &&
                !categories.some((c) => c.menuCategoryId === pickedCategoryId)))
    ) {
        setPickedCategoryId(undefined);
    }
    const categoryId =
        pickedCategoryId === undefined ? savedCategoryId : pickedCategoryId;

    const photo = usePhotoUpload(
        menu ? (file: File) => uploadMenuImage(menu.menuId, file) : null,
        onMenuChanged,
    );
    useUnsavedGuard(
        photo.file !== null ||
            categoryId !== savedCategoryId ||
            menuName.trim() !== (menu?.menuName ?? "") ||
            menuDescription.trim() !== (menu?.menuDescription ?? "") ||
            menuPrice !== (menu?.menuPrice ?? null),
    );
    const toggle = useOptimisticToggle();
    // 품절 스위치는 누르는 즉시 바뀐 값을 보여준다(옵티미스틱, F5). 실패하면 menu가 그대로라 자동으로 되돌아간다
    const [optimisticMenu, setOptimisticSoldOut] = useOptimistic(
        menu,
        (state, soldOut: boolean) => (state ? { ...state, soldOut } : state),
    );

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const errors = validate(menuName, menuDescription, menuPrice);
        setFieldErrors(errors);
        if (Object.keys(errors).length > 0) {
            return;
        }
        const trimmedDescription = menuDescription.trim();
        onSubmit(
            {
                menuName: menuName.trim(),
                menuDescription: trimmedDescription || null,
                menuPrice: menuPrice as number,
                menuCategoryId: categoryId,
            },
            photo.file,
        );
    }

    function handleSoldOutToggle(nextSoldOut: boolean) {
        if (!menu) {
            return;
        }
        const menuId = menu.menuId;
        toggle(
            menuId,
            () => setOptimisticSoldOut(nextSoldOut),
            async () =>
                onMenuChanged(await changeMenuSoldOut(menuId, nextSoldOut)),
            "품절 상태를 바꾸지 못했어요",
        );
    }

    const photoInputId = `${formId}-photo`;

    return (
        <form
            id={formId}
            onSubmit={handleSubmit}
            noValidate
            className="flex flex-col gap-4"
        >
            <div className="flex min-w-0 items-center gap-4">
                <PictureFrame
                    src={photo.previewUrl ?? menu?.imageUrl}
                    alt={menu ? `${menu.menuName} 사진` : "메뉴 사진"}
                    placeholderLabel="메뉴 사진"
                    shape="square"
                    className="size-24 shrink-0"
                />
                <div className="relative flex min-w-0 flex-col gap-2">
                    <PhotoPickButton
                        id={photoInputId}
                        onPick={photo.pick}
                        pending={photo.pending}
                        disabled={savePending}
                    />
                    <PhotoHint waiting={photo.file !== null} />
                </div>
            </div>
            {photo.error && (
                <p role="alert" className="text-caption text-danger-text">
                    {photo.error}
                </p>
            )}
            <SelectField
                label="카테고리"
                value={categoryId ?? ""}
                onChange={(event) =>
                    setPickedCategoryId(
                        event.target.value ? Number(event.target.value) : null,
                    )
                }
                disabled={savePending}
            >
                <option value="">분류 없음</option>
                {categories.map((category) => (
                    <option
                        key={category.menuCategoryId}
                        value={category.menuCategoryId}
                    >
                        {category.menuCategoryName}
                    </option>
                ))}
            </SelectField>
            <TextField
                label="메뉴 이름"
                value={menuName}
                onChange={(event) => setMenuName(event.target.value)}
                error={fieldErrors.menuName}
                disabled={savePending}
                maxLength={50}
            />
            <TextAreaField
                label="설명 (선택, 100자 이하)"
                value={menuDescription}
                onChange={(event) => setMenuDescription(event.target.value)}
                error={fieldErrors.menuDescription}
                disabled={savePending}
                maxLength={100}
            />
            <AmountField
                label="가격"
                value={menuPrice}
                onChange={setMenuPrice}
                error={fieldErrors.menuPrice}
                disabled={savePending}
            />
            <div className="flex min-h-12 items-center justify-between gap-3">
                <span className="text-body font-medium text-text-primary">
                    {optimisticMenu?.soldOut ? "품절" : "판매 중"}
                </span>
                <Switch
                    checked={!optimisticMenu?.soldOut}
                    onChange={(selling) => handleSoldOutToggle(!selling)}
                    label="판매"
                    disabled={!menu}
                />
            </div>
        </form>
    );
}
