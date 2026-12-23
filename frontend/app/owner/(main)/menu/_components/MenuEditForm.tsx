"use client";

import { useState, type FormEvent } from "react";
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
import { UnsavedGuard } from "@/components/common/UnsavedGuard";
import { usePhotoUpload } from "@/hooks/usePhotoUpload";
import { uploadMenuImage } from "@/lib/api/menu";
import {
    hasRemovedIds,
    sameOptions,
    toOptionInput,
} from "@/lib/utils/menuOption";
import type {
    MenuCategory,
    MenuItem,
    MenuOptionGroupDraft,
    MenuSaveRequest,
} from "@/types/menu";
import { OptionSection } from "./OptionSection";

/** 서버 검증과 같은 범위 (D7). 클라이언트에서 먼저 걸러 불필요한 요청을 줄인다. */
const MENU_PRICE_MAX = 1_000_000;
/** 가게당 대표 메뉴 수 — 서버 제한과 같다. */
const SIGNATURE_MAX = 10;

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
    /** 수정 모드일 때 현재 값. 추가 모드면 null — 품절·대표 스위치를 잠그고, 고른 사진은 저장할 때 함께 올린다. */
    menu: MenuItem | null;
    categories: MenuCategory[];
    /** 가게의 메뉴 — 옵션을 가져올 메뉴를 여기서 고른다. */
    menus: MenuItem[];
    /** 선택지 품절은 저장 버튼과 무관하게 바로 바꾼다. */
    onOptionSoldOutChange: (
        menu: MenuItem,
        menuOptionId: number,
        soldOut: boolean,
    ) => void;
    /** 저장 요청 처리 중 — 입력을 잠근다(부모의 useAsyncAction에서 받는다). */
    savePending: boolean;
    /**
     * 유효성 통과 후 저장 요청(추가·수정 공통). 실제 API 호출·오류 처리는 부모가 맡는다.
     * photo는 추가 모드에서 미리 고른 사진이다.
     */
    onSubmit: (request: MenuSaveRequest, photo: File | null) => void;
    /** 사진 업로드가 성공하면 최신 메뉴 값을 부모(목록)에 알린다. */
    onImageChanged: (menu: MenuItem) => void;
    onSoldOutChange: (menu: MenuItem, soldOut: boolean) => void;
    onSignatureChange: (menu: MenuItem, signature: boolean) => void;
    /** 가게의 지금 대표 메뉴 수. */
    signatureCount: number;
}

/**
 * 메뉴 추가·수정 입력 폼 (D8). 태블릿·PC 오른쪽 패널, 모바일 추가·수정 화면이 이 컴포넌트
 * 하나를 그대로 쓴다. 저장·삭제 버튼은 화면마다 위치가 달라 이 컴포넌트 밖에 두고,
 * 저장 버튼은 `formId`로 이 폼을 가리켜 제출한다(HTML `form` 속성).
 * 옵션 영역은 입력 폼 밖에 두지만 저장할 때 함께 보낸다.
 * 수정 모드의 사진 업로드·품절·대표·옵션 품절 전환은 저장 버튼과 무관하게 즉시 반영한다 (D3·D4).
 */
export function MenuEditForm({
    formId,
    menu,
    categories,
    menus,
    onOptionSoldOutChange,
    savePending,
    onSubmit,
    onImageChanged,
    onSoldOutChange,
    onSignatureChange,
    signatureCount,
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

    // null이면 옵션을 건드리지 않은 상태 — 저장된 값을 보여주고 저장할 때 보내지 않는다
    const [optionDraft, setOptionDraft] = useState<
        MenuOptionGroupDraft[] | null
    >(null);
    const savedOptions = menu?.optionGroups ?? [];
    // 고친 값이 저장됐거나 다른 화면에서 옵션이 지워졌으면 저장된 값으로 돌아간다
    if (
        optionDraft !== null &&
        (sameOptions(optionDraft, savedOptions) ||
            hasRemovedIds(optionDraft, savedOptions))
    ) {
        setOptionDraft(null);
    }

    const photo = usePhotoUpload(
        menu ? (file: File) => uploadMenuImage(menu.menuId, file) : null,
        onImageChanged,
    );
    const dirty =
        photo.file !== null ||
        optionDraft !== null ||
        categoryId !== savedCategoryId ||
        menuName.trim() !== (menu?.menuName ?? "") ||
        menuDescription.trim() !== (menu?.menuDescription ?? "") ||
        menuPrice !== (menu?.menuPrice ?? null);
    const signatureFull =
        menu !== null && !menu.signature && signatureCount >= SIGNATURE_MAX;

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
                optionGroups: optionDraft && toOptionInput(optionDraft),
            },
            photo.file,
        );
    }

    const photoInputId = `${formId}-photo`;
    const signatureHintId = `${formId}-signature-hint`;

    return (
        <div className="flex flex-col gap-4">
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
                            event.target.value
                                ? Number(event.target.value)
                                : null,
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
                        {menu?.soldOut ? "품절" : "판매 중"}
                    </span>
                    <Switch
                        checked={!menu?.soldOut}
                        onChange={(selling) =>
                            menu && onSoldOutChange(menu, !selling)
                        }
                        label="판매"
                        disabled={!menu}
                    />
                </div>
                <div className="flex min-h-12 items-center justify-between gap-3">
                    <div className="flex min-w-0 flex-col">
                        <span className="text-body font-medium text-text-primary">
                            대표 메뉴
                        </span>
                        <span
                            id={signatureHintId}
                            className={`text-caption ${signatureFull ? "text-danger-text" : "text-text-tertiary"}`}
                        >
                            {signatureFull
                                ? `${SIGNATURE_MAX}개까지 고를 수 있어요. 다른 메뉴를 먼저 꺼 주세요`
                                : `손님 화면 맨 위에 모아 보여요 · ${signatureCount}/${SIGNATURE_MAX}`}
                        </span>
                    </div>
                    <Switch
                        checked={menu?.signature ?? false}
                        onChange={(next) =>
                            menu && onSignatureChange(menu, next)
                        }
                        label="대표 메뉴"
                        describedBy={signatureHintId}
                        disabled={!menu || signatureFull}
                    />
                </div>
            </form>
            <OptionSection
                groups={optionDraft ?? savedOptions}
                onChange={setOptionDraft}
                menu={menu}
                sources={menus.filter(
                    (m) =>
                        m.menuId !== menu?.menuId && m.optionGroups.length > 0,
                )}
                disabled={savePending}
                onSoldOutChange={(menuOptionId, soldOut) =>
                    menu && onOptionSoldOutChange(menu, menuOptionId, soldOut)
                }
            />
            <UnsavedGuard dirty={dirty} />
        </div>
    );
}
