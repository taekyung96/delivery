"use client";

import Link from "next/link";
import { useState } from "react";
import { AddressSummary } from "@/components/common/AddressSummary";
import { buttonClass } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { EmptyState } from "@/components/common/EmptyState";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { LoadError } from "@/components/common/LoadError";
import { useToast } from "@/components/common/Toast";
import { BottomBar } from "@/components/layout/BottomBar";
import { PinIcon } from "@/components/layout/CustomerIcons";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { messageOf } from "@/lib/api/client";
import {
    changeDefaultAddress,
    deleteAddress,
    fetchAddresses,
} from "@/lib/api/my";
import { ADDRESS_MAX_COUNT } from "@/lib/constants/address";
import type { UserAddress } from "@/types/my";

const TEXT_BUTTON_CLASS =
    "inline-flex min-h-11 items-center px-2 text-label font-bold text-text-secondary disabled:opacity-50";

/** 저장한 배송지 목록. */
export function AddressListView() {
    const { data, error, reload } = useLoad(
        "my-addresses",
        fetchAddresses,
        "배송지를 불러오지 못했어요",
    );
    const [deleting, setDeleting] = useState<UserAddress | null>(null);
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    async function makeDefault(address: UserAddress) {
        try {
            await run(() => changeDefaultAddress(address.userAddressId));
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "기본 배송지를 바꾸지 못했어요"),
            });
        }
        reload();
    }

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title="배송지 관리" backHref="/my" />
            {error ? (
                <LoadError onRetry={reload} />
            ) : !data ? (
                <div className="px-6 pt-2">
                    <ListSkeleton label="배송지를 불러오는 중이에요" />
                </div>
            ) : data.length === 0 ? (
                <EmptyState
                    plain
                    icon={<PinIcon />}
                    title="저장한 배송지가 없어요"
                    description="배송지를 저장하면 주문할 때 바로 고를 수 있어요"
                />
            ) : (
                <ul className="flex flex-col gap-3 px-6 pt-2 pb-6">
                    {data.map((address) => (
                        <li
                            key={address.userAddressId}
                            className="flex flex-col rounded-xl border border-border-default px-5 pt-4 pb-2"
                        >
                            <AddressSummary address={address} />
                            <div className="-mx-2 mt-1 flex">
                                <Link
                                    href={`/my/addresses/${address.userAddressId}`}
                                    aria-label={`${address.addressName} 수정`}
                                    className={TEXT_BUTTON_CLASS}
                                >
                                    수정
                                </Link>
                                <button
                                    type="button"
                                    aria-label={`${address.addressName} 삭제`}
                                    className={TEXT_BUTTON_CLASS}
                                    onClick={() => setDeleting(address)}
                                >
                                    삭제
                                </button>
                                {!address.defaultAddress && (
                                    <button
                                        type="button"
                                        aria-label={`${address.addressName} 기본으로 설정`}
                                        disabled={pending}
                                        className={`${TEXT_BUTTON_CLASS} ml-auto`}
                                        onClick={() => makeDefault(address)}
                                    >
                                        기본으로 설정
                                    </button>
                                )}
                            </div>
                        </li>
                    ))}
                </ul>
            )}
            {data && (
                <BottomBar>
                    {data.length < ADDRESS_MAX_COUNT ? (
                        <Link
                            href="/my/addresses/new"
                            className={buttonClass()}
                        >
                            새 배송지 추가
                        </Link>
                    ) : (
                        <p className="py-4 text-center text-label text-text-secondary">
                            배송지는 {ADDRESS_MAX_COUNT}곳까지 저장할 수 있어요
                        </p>
                    )}
                </BottomBar>
            )}
            <ConfirmDialog
                open={deleting !== null}
                onClose={() => setDeleting(null)}
                title="배송지를 지울까요?"
                confirmLabel="삭제"
                errorMessage="배송지를 지우지 못했어요"
                onConfirm={async () => {
                    if (deleting) {
                        await deleteAddress(deleting.userAddressId);
                    }
                    setDeleting(null);
                    reload();
                }}
            >
                <p className="text-body-sm break-keep text-text-secondary">
                    ‘{deleting?.addressName}’ 배송지를 지워요. 지난 주문의
                    주소는 바뀌지 않아요.
                </p>
            </ConfirmDialog>
        </main>
    );
}
