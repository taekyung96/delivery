"use client";

import { useEffect, useState, type ChangeEvent, type ReactNode } from "react";
import { AmountField } from "@/components/common/AmountField";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PictureFrame } from "@/components/common/PictureFrame";
import { SelectField } from "@/components/common/SelectField";
import { Spinner } from "@/components/common/Spinner";
import { Switch } from "@/components/common/Switch";
import { TextField } from "@/components/common/TextField";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useCodes } from "@/hooks/useCodes";
import { ApiError } from "@/lib/api/client";
import {
    changeStoreOpen,
    fetchMyStore,
    saveMyStore,
    uploadStoreImage,
} from "@/lib/api/store";
import type { StoreDetail } from "@/types/store";

/** 서버 검증과 같은 범위 (D9). 클라이언트에서 먼저 걸러 불필요한 요청을 줄인다. */
const MIN_ORDER_AMOUNT_MAX = 1_000_000;
const DELIVERY_FEE_MAX = 100_000;
/** 서버의 FILE_TOO_LARGE 기준과 같다. 업로드 전에 같은 문구로 먼저 막는다. */
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

interface FieldErrors {
    storeName?: string;
    categoryCode?: string;
    minOrderAmount?: string;
    deliveryFee?: string;
}

/**
 * 가게 기본 정보·주문 조건 입력값을 서버 검증과 같은 규칙으로 확인한다.
 * 문제가 있는 필드만 담아 돌려준다(빈 객체면 통과).
 */
function validate(
    storeName: string,
    categoryCode: string,
    minOrderAmount: number | null,
    deliveryFee: number | null,
): FieldErrors {
    const errors: FieldErrors = {};
    const trimmedName = storeName.trim();
    if (trimmedName.length < 1 || trimmedName.length > 50) {
        errors.storeName = "가게 이름은 1~50자로 입력해 주세요";
    }
    if (!categoryCode) {
        errors.categoryCode = "가게 분류를 선택해 주세요";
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

/** 서버가 내려준 ApiError 메시지를 그대로 보여주고, 아니면 공용 문구로 대신한다. */
function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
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
 * 가게가 없으면(첫 방문) 빈 폼을 보여주고, 저장하면 그 값으로 가게가 만들어진다.
 */
export function StoreForm() {
    const { codes, loading: codesLoading } = useCodes("STORE_CATEGORY");

    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);
    const [store, setStore] = useState<StoreDetail | null>(null);

    const [storeName, setStoreName] = useState("");
    const [categoryCode, setCategoryCode] = useState("");
    const [minOrderAmount, setMinOrderAmount] = useState<number | null>(null);
    const [deliveryFee, setDeliveryFee] = useState<number | null>(null);
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});

    const saveAction = useAsyncAction();
    const [saveMessage, setSaveMessage] = useState<string | null>(null);
    const [saveError, setSaveError] = useState<string | null>(null);

    const openAction = useAsyncAction();
    const [openError, setOpenError] = useState<string | null>(null);

    const photoAction = useAsyncAction();
    const [uploadError, setUploadError] = useState<string | null>(null);

    // 처음 들어왔을 때 가게 정보를 불러와 입력값을 채운다. 가게가 없으면 빈 폼 그대로 둔다
    useEffect(() => {
        let active = true;
        fetchMyStore()
            .then((result) => {
                if (!active) {
                    return;
                }
                setStore(result);
                if (result) {
                    setStoreName(result.storeName);
                    setCategoryCode(result.categoryCode);
                    setMinOrderAmount(result.minOrderAmount);
                    setDeliveryFee(result.deliveryFee);
                }
            })
            .catch((err: unknown) => {
                if (active) {
                    setLoadError(
                        messageOf(err, "가게 정보를 불러오지 못했어요"),
                    );
                }
            })
            .finally(() => {
                if (active) {
                    setLoading(false);
                }
            });
        return () => {
            active = false;
        };
    }, []);

    async function handleSave() {
        const errors = validate(
            storeName,
            categoryCode,
            minOrderAmount,
            deliveryFee,
        );
        setFieldErrors(errors);
        setSaveMessage(null);
        setSaveError(null);
        if (Object.keys(errors).length > 0) {
            return;
        }
        try {
            const result = await saveAction.run(() =>
                saveMyStore({
                    storeName: storeName.trim(),
                    categoryCode,
                    minOrderAmount: minOrderAmount as number,
                    deliveryFee: deliveryFee as number,
                }),
            );
            if (!result) {
                return;
            }
            setStore(result);
            setStoreName(result.storeName);
            setCategoryCode(result.categoryCode);
            setMinOrderAmount(result.minOrderAmount);
            setDeliveryFee(result.deliveryFee);
            setSaveMessage("저장했어요");
        } catch (err) {
            setSaveError(messageOf(err, "저장하지 못했어요"));
        }
    }

    async function handleOpenToggle(nextOpen: boolean) {
        if (!store) {
            return;
        }
        setOpenError(null);
        try {
            const result = await openAction.run(() =>
                changeStoreOpen(nextOpen),
            );
            if (result) {
                setStore(result);
            }
        } catch (err) {
            setOpenError(messageOf(err, "영업 상태를 바꾸지 못했어요"));
        }
    }

    function handlePhotoChange(event: ChangeEvent<HTMLInputElement>) {
        const file = event.target.files?.[0];
        // 같은 파일을 다시 골라도 onChange가 또 일어나도록 매번 비워 둔다
        event.target.value = "";
        if (!file) {
            return;
        }
        if (file.size > MAX_IMAGE_BYTES) {
            setUploadError("5MB 이하 사진만 올릴 수 있어요");
            return;
        }
        setUploadError(null);
        photoAction
            .run(() => uploadStoreImage(file))
            .then((result) => {
                if (result) {
                    setStore(result);
                }
            })
            .catch((err: unknown) =>
                setUploadError(messageOf(err, "사진을 올리지 못했어요")),
            );
    }

    if (loading) {
        return (
            <>
                <PageHeader title="가게 관리" />
                <PageBody>
                    <p
                        role="status"
                        className="flex items-center gap-2 text-body-sm text-text-secondary"
                    >
                        <Spinner size="sm" />
                        불러오는 중이에요
                    </p>
                </PageBody>
            </>
        );
    }

    const saveStatus = saveError ? (
        <span role="alert" className="text-caption text-danger-text">
            {saveError}
        </span>
    ) : saveMessage ? (
        <span role="status" className="text-caption text-success">
            {saveMessage}
        </span>
    ) : null;

    return (
        <>
            <PageHeader
                title="가게 관리"
                actions={
                    <div className="flex items-center gap-3">
                        {saveStatus}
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
                        />
                    )}
                    {!store && !loadError && (
                        <NoticeBox
                            variant="info"
                            title="가게 정보를 먼저 저장해 주세요"
                            description="기본 정보를 저장하면 영업 상태를 켜고 사진을 올릴 수 있어요."
                        />
                    )}
                    <div className="flex flex-col gap-3 md:grid md:grid-cols-2 md:items-start md:gap-4">
                        <div className="flex flex-col gap-3 md:gap-4">
                            <SectionCard title="영업 상태">
                                <div className="flex min-h-12 items-center justify-between gap-4">
                                    <span
                                        className={`flex items-center gap-2 text-heading font-bold ${store?.open ? "text-success" : "text-text-tertiary"}`}
                                    >
                                        <span
                                            className={`size-2.5 rounded-full ${store?.open ? "bg-success" : "bg-text-tertiary"}`}
                                        />
                                        {store?.open ? "영업 중" : "준비 중"}
                                    </span>
                                    <Switch
                                        checked={store?.open ?? false}
                                        onChange={handleOpenToggle}
                                        label="영업 상태"
                                        disabled={!store || openAction.pending}
                                    />
                                </div>
                                <p className="text-caption text-text-tertiary">
                                    끄면 손님 화면에 &quot;준비 중&quot;으로
                                    보이고 새 주문을 받지 않아요
                                </p>
                                {openError && (
                                    <p
                                        role="alert"
                                        className="text-caption text-danger-text"
                                    >
                                        {openError}
                                    </p>
                                )}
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
                                <SelectField
                                    id="store-category"
                                    label="가게 분류"
                                    value={categoryCode}
                                    onChange={(event) =>
                                        setCategoryCode(event.target.value)
                                    }
                                    options={codes.map((item) => ({
                                        value: item.code,
                                        label: item.codeName,
                                    }))}
                                    placeholder={
                                        codesLoading
                                            ? "불러오는 중"
                                            : "선택해 주세요"
                                    }
                                    error={fieldErrors.categoryCode}
                                />
                            </SectionCard>
                        </div>
                        <div className="flex flex-col gap-3 md:gap-4">
                            <SectionCard title="대표 사진">
                                <PictureFrame
                                    src={store?.imageUrl}
                                    alt="가게 대표 사진"
                                    placeholderLabel="가게 대표 사진"
                                />
                                <div className="flex items-center justify-between gap-3">
                                    <span className="text-caption text-text-tertiary">
                                        jpg · png · webp, 5MB 이하
                                    </span>
                                    <label
                                        htmlFor="store-image-input"
                                        aria-disabled={
                                            !store || photoAction.pending
                                        }
                                        className="inline-flex h-11 shrink-0 cursor-pointer items-center justify-center gap-2 rounded-md bg-bg-muted px-4 text-label font-bold text-text-button-secondary aria-disabled:pointer-events-none aria-disabled:opacity-50"
                                    >
                                        {photoAction.pending && (
                                            <Spinner size="sm" />
                                        )}
                                        사진 바꾸기
                                    </label>
                                    <input
                                        id="store-image-input"
                                        type="file"
                                        accept="image/jpeg,image/png,image/webp"
                                        className="sr-only"
                                        disabled={!store || photoAction.pending}
                                        onChange={handlePhotoChange}
                                    />
                                </div>
                                {uploadError && (
                                    <p
                                        role="alert"
                                        className="text-caption text-danger-text"
                                    >
                                        {uploadError}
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
                {saveStatus}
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
        </>
    );
}
