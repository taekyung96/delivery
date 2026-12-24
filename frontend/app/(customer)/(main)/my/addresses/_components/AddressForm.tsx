"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { CheckboxField } from "@/components/common/CheckboxField";
import { Chip } from "@/components/common/Chip";
import { TextAreaField } from "@/components/common/TextAreaField";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { BottomBar } from "@/components/layout/BottomBar";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";
import { isPhone } from "@/lib/utils/phone";
import type { UserAddress, UserAddressInput } from "@/types/my";
import { AddressSearchDialog } from "./AddressSearchDialog";

const PRESET_NAMES = ["집", "회사"];

type Errors = Partial<
    Record<"addressName" | "address" | "receiverPhone", string>
>;

/** 배송지 입력. 새 배송지와 수정이 함께 쓴다. */
export function AddressForm({
    title,
    backHref,
    initial,
    onSubmit,
}: {
    title: string;
    backHref: string;
    initial?: UserAddress;
    onSubmit: (input: UserAddressInput) => Promise<void>;
}) {
    const [form, setForm] = useState<UserAddressInput>({
        addressName: initial?.addressName ?? PRESET_NAMES[0],
        address: initial?.address ?? "",
        addressDetail: initial?.addressDetail ?? "",
        receiverPhone: initial?.receiverPhone ?? "",
        defaultAddress: initial?.defaultAddress ?? false,
    });
    const [customName, setCustomName] = useState(
        !PRESET_NAMES.includes(form.addressName),
    );
    const [errors, setErrors] = useState<Errors>({});
    const [searching, setSearching] = useState(false);
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    function change(patch: Partial<UserAddressInput>) {
        setForm((current) => ({ ...current, ...patch }));
        setErrors((current) => {
            const next = { ...current };
            for (const key of Object.keys(patch)) {
                delete next[key as keyof Errors];
            }
            return next;
        });
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const invalid: Errors = {};
        if (!form.addressName.trim()) {
            invalid.addressName = "배송지 이름을 적어 주세요";
        }
        if (!form.address) {
            invalid.address = "주소를 검색해 주세요";
        }
        if (!isPhone(form.receiverPhone)) {
            invalid.receiverPhone = "연락처를 확인해 주세요";
        }
        setErrors(invalid);
        const [first] = Object.keys(invalid);
        if (first) {
            document.getElementById(first)?.focus();
            return;
        }
        try {
            await run(() => onSubmit(form));
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "배송지를 저장하지 못했어요"),
            });
        }
    }

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title={title} backHref={backHref} />
            <form
                noValidate
                onSubmit={handleSubmit}
                className="flex flex-1 flex-col"
            >
                <div className="flex flex-col gap-5 px-6 pt-2 pb-6">
                    <div className="flex flex-col gap-2">
                        <span className="text-label font-medium text-text-secondary">
                            이름
                        </span>
                        <div
                            role="radiogroup"
                            aria-label="배송지 이름"
                            className="flex gap-2"
                        >
                            {PRESET_NAMES.map((name) => (
                                <Chip
                                    key={name}
                                    selected={
                                        !customName && form.addressName === name
                                    }
                                    onSelect={() => {
                                        setCustomName(false);
                                        change({ addressName: name });
                                    }}
                                >
                                    {name}
                                </Chip>
                            ))}
                            <Chip
                                selected={customName}
                                onSelect={() => {
                                    if (!customName) {
                                        setCustomName(true);
                                        change({ addressName: "" });
                                    }
                                }}
                            >
                                직접 입력
                            </Chip>
                        </div>
                        {customName && (
                            <TextField
                                id="addressName"
                                label="배송지 이름"
                                placeholder="예) 부모님 댁"
                                maxLength={20}
                                value={form.addressName}
                                error={errors.addressName}
                                onChange={(event) =>
                                    change({ addressName: event.target.value })
                                }
                            />
                        )}
                    </div>
                    <div className="flex items-start gap-2">
                        <div className="min-w-0 flex-1">
                            <TextAreaField
                                id="address"
                                label="주소"
                                readOnly
                                className="w-full read-only:bg-bg-subtle"
                                value={form.address}
                                error={errors.address}
                                onClick={() => setSearching(true)}
                            />
                        </div>
                        <Button
                            variant="secondary"
                            size="medium"
                            className="mt-7 h-13 shrink-0"
                            onClick={() => setSearching(true)}
                        >
                            주소 검색
                        </Button>
                    </div>
                    <TextField
                        label="상세주소"
                        placeholder="예) 4층 401호"
                        maxLength={100}
                        value={form.addressDetail}
                        onChange={(event) =>
                            change({ addressDetail: event.target.value })
                        }
                    />
                    <TextField
                        id="receiverPhone"
                        label="연락처"
                        type="tel"
                        autoComplete="tel"
                        maxLength={13}
                        value={form.receiverPhone}
                        error={errors.receiverPhone}
                        onChange={(event) =>
                            change({ receiverPhone: event.target.value })
                        }
                    />
                    <CheckboxField
                        checked={form.defaultAddress}
                        // 기본 배송지는 다른 배송지를 기본으로 정해야 풀린다
                        disabled={initial?.defaultAddress}
                        onChange={(event) =>
                            change({ defaultAddress: event.target.checked })
                        }
                    >
                        기본 배송지로 설정
                    </CheckboxField>
                </div>
                <BottomBar>
                    <Button type="submit" loading={pending}>
                        저장
                    </Button>
                </BottomBar>
            </form>
            {searching && (
                <AddressSearchDialog
                    onClose={() => setSearching(false)}
                    onSelect={(address) => {
                        change({ address });
                        setSearching(false);
                    }}
                />
            )}
        </main>
    );
}
