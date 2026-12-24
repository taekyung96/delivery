"use client";

import { useState } from "react";
import { AddressSearchDialog } from "@/components/common/AddressSearchDialog";
import { Button } from "@/components/common/Button";
import { TextAreaField } from "@/components/common/TextAreaField";

/** 주소 검색으로만 채우는 주소 칸. */
export function AddressSearchField({
    id,
    value,
    error,
    onChange,
}: {
    id: string;
    value: string;
    error?: string;
    onChange: (address: string) => void;
}) {
    const [searching, setSearching] = useState(false);
    return (
        <>
            <div className="flex items-start gap-2">
                <div className="min-w-0 flex-1">
                    <TextAreaField
                        id={id}
                        label="주소"
                        placeholder="주소를 검색해 주세요"
                        readOnly
                        className="w-full read-only:bg-bg-subtle"
                        value={value}
                        error={error}
                        onClick={() => setSearching(true)}
                    />
                </div>
                <Button
                    variant="secondary"
                    size="medium"
                    className="mt-7 h-13 shrink-0 compact:h-10"
                    onClick={() => setSearching(true)}
                >
                    주소 검색
                </Button>
            </div>
            {searching && (
                <AddressSearchDialog
                    onClose={() => setSearching(false)}
                    onSelect={(address) => {
                        onChange(address);
                        setSearching(false);
                    }}
                />
            )}
        </>
    );
}
