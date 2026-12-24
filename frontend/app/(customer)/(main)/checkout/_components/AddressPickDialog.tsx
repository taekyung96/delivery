"use client";

import Link from "next/link";
import { useState } from "react";
import { AddressSummary } from "@/components/common/AddressSummary";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { PlusIcon } from "@/components/common/PlusIcon";
import { ADDRESS_MAX_COUNT } from "@/lib/constants/address";
import type { UserAddress } from "@/types/my";

/** 저장한 배송지 고르기. 열 때마다 새로 마운트한다. */
export function AddressPickDialog({
    addresses,
    selectedId,
    onClose,
    onPick,
}: {
    addresses: UserAddress[];
    selectedId: number;
    onClose: () => void;
    onPick: (userAddressId: number) => void;
}) {
    const [picked, setPicked] = useState(selectedId);

    return (
        <Dialog open onClose={onClose} title="어디로 배달할까요?">
            <div
                role="radiogroup"
                aria-label="배송지"
                className="flex flex-col gap-2"
            >
                {addresses.map((address) => {
                    const checked = address.userAddressId === picked;
                    return (
                        <label
                            key={address.userAddressId}
                            className={`flex items-start gap-3 rounded-xl border-2 p-4 ${checked ? "border-primary" : "border-border-default"}`}
                        >
                            <input
                                type="radio"
                                name="userAddressId"
                                checked={checked}
                                onChange={() =>
                                    setPicked(address.userAddressId)
                                }
                                className="size-6 shrink-0 accent-primary"
                            />
                            <AddressSummary address={address} />
                        </label>
                    );
                })}
            </div>
            {addresses.length < ADDRESS_MAX_COUNT && (
                <Link
                    href="/my/addresses/new?from=checkout"
                    onClick={onClose}
                    className="flex min-h-12 items-center gap-2 text-body-sm font-bold text-primary"
                >
                    <PlusIcon size={20} />새 배송지 추가
                </Link>
            )}
            <Button size="medium" onClick={() => onPick(picked)}>
                이 주소로 배달받기
            </Button>
        </Dialog>
    );
}
