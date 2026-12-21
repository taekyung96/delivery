"use client";

import { useState, type ChangeEvent, type FormEvent } from "react";
import { AmountField } from "@/components/common/AmountField";
import { PictureFrame } from "@/components/common/PictureFrame";
import { Spinner } from "@/components/common/Spinner";
import { Switch } from "@/components/common/Switch";
import { TextAreaField } from "@/components/common/TextAreaField";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError } from "@/lib/api/client";
import { changeMenuSoldOut, uploadMenuImage } from "@/lib/api/menu";
import type { MenuItem, MenuSaveRequest } from "@/types/menu";

/** 서버 검증과 같은 범위 (D7). 클라이언트에서 먼저 걸러 불필요한 요청을 줄인다. */
const MENU_PRICE_MAX = 1_000_000;
/** 서버의 FILE_TOO_LARGE 기준과 같다. */
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

interface FieldErrors {
    menuName?: string;
    menuDescription?: string;
    menuPrice?: string;
}

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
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
    /** 수정 모드일 때 현재 값. 추가 모드면 null — 사진·품절 스위치는 이 값으로 활성화 여부를 정한다. */
    menu: MenuItem | null;
    /** 저장 요청 처리 중 — 입력을 잠근다(부모의 useAsyncAction에서 받는다). */
    savePending: boolean;
    saveError?: string | null;
    /** 유효성 통과 후 저장 요청(추가·수정 공통). 실제 API 호출·오류 처리는 부모가 맡는다. */
    onSubmit: (request: MenuSaveRequest) => void;
    /** 사진 업로드·품절 전환이 성공하면 최신 메뉴 값을 부모(목록)에 알린다. */
    onMenuChanged: (menu: MenuItem) => void;
}

/**
 * 메뉴 추가·수정 입력 폼 (D8). 태블릿·PC 오른쪽 패널, 모바일 추가·수정 화면이 이 컴포넌트
 * 하나를 그대로 쓴다. 저장·삭제 버튼은 화면마다 위치가 달라 이 컴포넌트 밖에 두고,
 * 저장 버튼은 `formId`로 이 폼을 가리켜 제출한다(HTML `form` 속성).
 * 사진 업로드·품절 전환은 저장 버튼과 무관하게 이 컴포넌트가 직접 즉시 반영한다 (D3·D4).
 */
export function MenuEditForm({
    formId,
    menu,
    savePending,
    saveError,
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

    const photoAction = useAsyncAction();
    const [photoError, setPhotoError] = useState<string | null>(null);
    const soldOutAction = useAsyncAction();
    const [soldOutError, setSoldOutError] = useState<string | null>(null);

    function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const errors = validate(menuName, menuDescription, menuPrice);
        setFieldErrors(errors);
        if (Object.keys(errors).length > 0) {
            return;
        }
        const trimmedDescription = menuDescription.trim();
        onSubmit({
            menuName: menuName.trim(),
            menuDescription: trimmedDescription || null,
            menuPrice: menuPrice as number,
        });
    }

    function handlePhotoChange(event: ChangeEvent<HTMLInputElement>) {
        const file = event.target.files?.[0];
        // 같은 파일을 다시 골라도 onChange가 또 일어나도록 매번 비워 둔다
        event.target.value = "";
        if (!file || !menu) {
            return;
        }
        if (file.size > MAX_IMAGE_BYTES) {
            setPhotoError("5MB 이하 사진만 올릴 수 있어요");
            return;
        }
        setPhotoError(null);
        photoAction
            .run(() => uploadMenuImage(menu.menuId, file))
            .then((result) => {
                if (result) {
                    onMenuChanged(result);
                }
            })
            .catch((err: unknown) =>
                setPhotoError(messageOf(err, "사진을 올리지 못했어요")),
            );
    }

    function handleSoldOutToggle(nextSoldOut: boolean) {
        if (!menu) {
            return;
        }
        setSoldOutError(null);
        soldOutAction
            .run(() => changeMenuSoldOut(menu.menuId, nextSoldOut))
            .then((result) => {
                if (result) {
                    onMenuChanged(result);
                }
            })
            .catch((err: unknown) =>
                setSoldOutError(messageOf(err, "품절 상태를 바꾸지 못했어요")),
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
                    src={menu?.imageUrl}
                    alt={menu ? `${menu.menuName} 사진` : "메뉴 사진"}
                    placeholderLabel="메뉴 사진"
                    shape="square"
                    className="size-24 shrink-0"
                />
                <div className="flex min-w-0 flex-col gap-2">
                    <label
                        htmlFor={photoInputId}
                        aria-disabled={!menu || photoAction.pending}
                        className="inline-flex h-11 shrink-0 cursor-pointer items-center justify-center gap-2 rounded-md bg-bg-muted px-4 text-label font-bold text-text-button-secondary aria-disabled:pointer-events-none aria-disabled:opacity-50"
                    >
                        {photoAction.pending && <Spinner size="sm" />}
                        사진 바꾸기
                    </label>
                    <input
                        id={photoInputId}
                        type="file"
                        accept="image/jpeg,image/png,image/webp"
                        className="sr-only"
                        disabled={!menu || photoAction.pending}
                        onChange={handlePhotoChange}
                    />
                    <span className="text-caption text-text-tertiary">
                        {menu
                            ? "jpg · png · webp, 5MB 이하"
                            : "먼저 저장한 뒤 사진을 올릴 수 있어요"}
                    </span>
                </div>
            </div>
            {photoError && (
                <p role="alert" className="text-caption text-danger-text">
                    {photoError}
                </p>
            )}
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
                    품절 처리
                </span>
                <Switch
                    checked={menu?.soldOut ?? false}
                    onChange={handleSoldOutToggle}
                    label="품절"
                    tone="danger"
                    disabled={!menu || soldOutAction.pending}
                />
            </div>
            {soldOutError && (
                <p role="alert" className="text-caption text-danger-text">
                    {soldOutError}
                </p>
            )}
            {saveError && (
                <p role="alert" className="text-caption text-danger-text">
                    {saveError}
                </p>
            )}
        </form>
    );
}
