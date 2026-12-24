"use client";

import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import { useState, type ReactNode } from "react";
import { AmountField } from "@/components/common/AmountField";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import {
    PhotoHint,
    PhotoPickButton,
} from "@/components/common/PhotoPickButton";
import { PictureFrame } from "@/components/common/PictureFrame";
import { PageLoading } from "@/components/common/PageLoading";
import { Switch } from "@/components/common/Switch";
import { TextField } from "@/components/common/TextField";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { UnsavedGuard } from "@/components/common/UnsavedGuard";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useCodes } from "@/hooks/useCodes";
import {
    PHOTO_FAILED_MESSAGE,
    saveWithPhoto,
    usePhotoUpload,
} from "@/hooks/usePhotoUpload";
import { messageOf } from "@/lib/api/client";
import { saveMyStore, uploadStoreImage } from "@/lib/api/store";
import { StoreCategoryField } from "./StoreCategoryField";

/** 서버 검증과 같은 범위 (D9). 클라이언트에서 먼저 걸러 불필요한 요청을 줄인다. */
const MIN_ORDER_AMOUNT_MAX = 1_000_000;
const DELIVERY_FEE_MAX = 100_000;

interface FieldErrors {
    storeName?: string;
    categoryCodes?: string;
    minOrderAmount?: string;
    deliveryFee?: string;
}

/**
 * 가게 기본 정보·주문 조건 입력값을 서버 검증과 같은 규칙으로 확인한다.
 * 문제가 있는 필드만 담아 돌려준다(빈 객체면 통과).
 */
function validate(
    storeName: string,
    categoryCodes: string[],
    minOrderAmount: number | null,
    deliveryFee: number | null,
): FieldErrors {
    const errors: FieldErrors = {};
    const trimmedName = storeName.trim();
    if (trimmedName.length < 1 || trimmedName.length > 50) {
        errors.storeName = "가게 이름은 1~50자로 입력해 주세요";
    }
    if (categoryCodes.length === 0) {
        errors.categoryCodes = "가게 분류를 선택해 주세요";
    }
    if (
        minOrderAmount === null ||
        minOrderAmount < 0 ||
        minOrderAmount > MIN_ORDER_AMOUNT_MAX
    ) {
        errors.minOrderAmount = "최소 주문 금액은 0~1,000,000원이에요";
    }
    if (
        deliveryFee === null ||
        deliveryFee < 0 ||
        deliveryFee > DELIVERY_FEE_MAX
    ) {
        errors.deliveryFee = "배달팁은 0~100,000원이에요";
    }
    return errors;
}

/** 카드 하나(제목 + 내용)의 공통 틀. 이 화면 안 4개 카드가 모양을 그대로 공유한다. */
function SectionCard({
    title,
    children,
}: {
    title: string;
    children: ReactNode;
}) {
    return (
        <section className="flex flex-col gap-3 rounded-xl border border-border-default p-5">
            <h2 className="text-subheading font-bold text-text-primary">
                {title}
            </h2>
            {children}
        </section>
    );
}

/**
 * 가게 관리 화면 본문. "/owner/store" 경로.
 * 영업 상태(즉시 반영)·기본 정보·대표 사진(즉시 업로드)·주문 조건을 다룬다 (D1·D3·D4).
 * 가게가 없으면(첫 방문) 빈 폼을 보여주고, 저장하면 그 값으로 가게가 만들어지며 미리 고른 사진도 함께 올라간다.
 */
export function StoreForm() {
    const { codes, loading: codesLoading } = useCodes("STORE_CATEGORY");
    const { showToast } = useToast();
    // 이 화면의 모바일 저장 바가 화면 아래 고정돼 있어 토스트를 그 위로 띄운다 (F2 bottomOffset)
    useToastBottomOffset(true);
    const {
        store,
        loading,
        error: loadError,
        setStore,
        setOpen,
        refresh,
    } = useOwnerStore();

    const [storeName, setStoreName] = useState("");
    const [pickedCodes, setPickedCodes] = useState<string[]>([]);
    const [minOrderAmount, setMinOrderAmount] = useState<number | null>(null);
    const [deliveryFee, setDeliveryFee] = useState<number | null>(null);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});

    const saveAction = useAsyncAction();

    const photo = usePhotoUpload(store ? uploadStoreImage : null, setStore);

    // 가게 정보를 불러오면(OwnerStoreProvider) 입력값을 채운다. storeId가 바뀔 때만 다시 채워
    // 영업 상태 전환 같은 다른 변경에는 입력 중인 값을 덮어쓰지 않는다
    const [filledStoreId, setFilledStoreId] = useState<number | null>(null);
    if (!loading && store && store.storeId !== filledStoreId) {
        setFilledStoreId(store.storeId);
        setStoreName(store.storeName);
        setPickedCodes(store.categoryCodes);
        setMinOrderAmount(store.minOrderAmount);
        setDeliveryFee(store.deliveryFee);
    }

    const dirty =
        photo.file !== null ||
        storeName.trim() !== (store?.storeName ?? "") ||
        [...pickedCodes].sort().join() !==
            [...(store?.categoryCodes ?? [])].sort().join() ||
        minOrderAmount !== (store?.minOrderAmount ?? null) ||
        deliveryFee !== (store?.deliveryFee ?? null);

    // 코드 목록에 없는 분류는 고른 목록에서 뺀다
    const categoryCodes =
        codes.length === 0
            ? pickedCodes
            : pickedCodes.filter((code) => codes.some((c) => c.code === code));

    async function handleSave() {
        const errors = validate(
            storeName,
            categoryCodes,
            minOrderAmount,
            deliveryFee,
        );
        setFieldErrors(errors);
        if (Object.keys(errors).length > 0) {
            return;
        }
        try {
            const outcome = await saveAction.run(() =>
                saveWithPhoto(
                    () =>
                        saveMyStore({
                            storeName: storeName.trim(),
                            categoryCodes,
                            minOrderAmount: minOrderAmount as number,
                            deliveryFee: deliveryFee as number,
                        }),
                    photo.file,
                    (_, file) => uploadStoreImage(file),
                ),
            );
            if (!outcome) {
                return;
            }
            const { saved: result, photoFailed } = outcome;
            photo.clear();
            setStore(result);
            setFilledStoreId(result.storeId);
            setStoreName(result.storeName);
            setPickedCodes(result.categoryCodes);
            setMinOrderAmount(result.minOrderAmount);
            setDeliveryFee(result.deliveryFee);
            showToast(
                photoFailed
                    ? { variant: "error", message: PHOTO_FAILED_MESSAGE }
                    : { variant: "success", message: "저장했어요" },
            );
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "저장하지 못했어요"),
                action: { label: "다시 시도", onClick: handleSave },
            });
        }
    }

    if (loading) {
        return (
            <>
                <PageHeader title="가게 관리" />
                <PageBody>
                    <PageLoading message="불러오는 중이에요" />
                </PageBody>
            </>
        );
    }

    return (
        <>
            <PageHeader
                title="가게 관리"
                actions={
                    <div className="flex items-center gap-3">
                        <Button
                            variant="primary"
                            size="medium"
                            onClick={handleSave}
                            loading={saveAction.pending}
                        >
                            저장
                        </Button>
                    </div>
                }
            />
            <PageBody>
                <div className="flex flex-col gap-3 md:gap-4">
                    {loadError && (
                        <NoticeBox
                            variant="warn"
                            title="가게 정보를 불러오지 못했어요"
                            description={loadError}
                            action={
                                <Button
                                    variant="warning"
                                    size="medium"
                                    onClick={() => void refresh()}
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
                            description="기본 정보를 저장하면 영업 상태를 켤 수 있어요."
                        />
                    )}
                    <div className="flex flex-col gap-3 md:grid md:grid-cols-2 md:items-start md:gap-4">
                        <div className="flex flex-col gap-3 md:gap-4">
                            <SectionCard title="영업 상태">
                                <div className="flex min-h-12 items-center justify-between gap-4">
                                    <StoreOpenStatus
                                        open={store?.open ?? false}
                                        size="lg"
                                    />
                                    <Switch
                                        checked={store?.open ?? false}
                                        onChange={setOpen}
                                        label="영업 상태"
                                        disabled={!store}
                                    />
                                </div>
                                <p className="text-caption text-text-tertiary">
                                    끄면 손님 화면에 &quot;준비 중&quot;으로
                                    보이고 새 주문을 받지 않아요
                                </p>
                            </SectionCard>
                            <SectionCard title="기본 정보">
                                <TextField
                                    id="store-name"
                                    label="가게 이름"
                                    value={storeName}
                                    onChange={(event) =>
                                        setStoreName(event.target.value)
                                    }
                                    error={fieldErrors.storeName}
                                    maxLength={50}
                                />
                                <StoreCategoryField
                                    codes={codes}
                                    loading={codesLoading}
                                    value={categoryCodes}
                                    onChange={setPickedCodes}
                                    error={fieldErrors.categoryCodes}
                                />
                            </SectionCard>
                        </div>
                        <div className="flex flex-col gap-3 md:gap-4">
                            <SectionCard title="대표 사진">
                                <PictureFrame
                                    src={photo.previewUrl ?? store?.imageUrl}
                                    alt="가게 대표 사진"
                                    placeholderLabel="가게 대표 사진"
                                />
                                <div className="flex items-center justify-between gap-3">
                                    <PhotoHint waiting={photo.file !== null} />
                                    <div className="relative shrink-0">
                                        <PhotoPickButton
                                            id="store-image-input"
                                            onPick={photo.pick}
                                            pending={photo.pending}
                                            disabled={saveAction.pending}
                                        />
                                    </div>
                                </div>
                                {photo.error && (
                                    <p
                                        role="alert"
                                        className="text-caption text-danger-text"
                                    >
                                        {photo.error}
                                    </p>
                                )}
                            </SectionCard>
                            <SectionCard title="주문 조건">
                                <AmountField
                                    id="store-min-order"
                                    label="최소 주문 금액"
                                    value={minOrderAmount}
                                    onChange={setMinOrderAmount}
                                    error={fieldErrors.minOrderAmount}
                                />
                                <AmountField
                                    id="store-fee"
                                    label="배달팁"
                                    value={deliveryFee}
                                    onChange={setDeliveryFee}
                                    error={fieldErrors.deliveryFee}
                                />
                            </SectionCard>
                        </div>
                    </div>
                </div>
            </PageBody>
            <div className="sticky bottom-0 flex flex-col gap-2 border-t border-border-default bg-white px-4 pt-3 pb-6 md:hidden">
                <Button
                    variant="primary"
                    size="large"
                    className="w-full"
                    onClick={handleSave}
                    loading={saveAction.pending}
                >
                    저장
                </Button>
            </div>
            <UnsavedGuard dirty={dirty} />
        </>
    );
}
