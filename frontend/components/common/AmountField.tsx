"use client";

import { useId, type ChangeEvent } from "react";
import { FIELD_CLASS } from "@/components/common/TextField";

interface AmountFieldProps {
    label: string;
    id?: string;
    /** 숫자 값. 입력칸이 비어 있으면 null. */
    value: number | null;
    onChange: (value: number | null) => void;
    error?: string;
    disabled?: boolean;
}

/**
 * 금액 숫자 입력. 천 단위 쉼표로 보여주고 칸 안쪽에 "원"을 붙인다.
 * 가게 주문 조건(최소 주문 금액·배달팁)뿐 아니라 메뉴 가격에도 그대로 재사용한다.
 */
export function AmountField({
    label,
    id,
    value,
    onChange,
    error,
    disabled,
}: AmountFieldProps) {
    const generatedId = useId();
    const inputId = id ?? generatedId;
    const errorId = `${inputId}-error`;
    const display = value === null ? "" : value.toLocaleString("ko-KR");

    // 쉼표 등 숫자가 아닌 문자를 지우고 정수로 바꾼다. 빈 값이면 null로 알린다
    function handleChange(event: ChangeEvent<HTMLInputElement>) {
        const digits = event.target.value.replace(/[^0-9]/g, "");
        onChange(digits === "" ? null : Number(digits));
    }

    return (
        <div className="flex flex-col gap-2">
            <label
                htmlFor={inputId}
                className="text-label font-medium text-text-secondary"
            >
                {label}
            </label>
            <div className="relative">
                <input
                    id={inputId}
                    inputMode="numeric"
                    value={display}
                    disabled={disabled}
                    aria-invalid={error ? true : undefined}
                    aria-describedby={error ? errorId : undefined}
                    onChange={handleChange}
                    className={`${FIELD_CLASS} w-full pr-11 text-right ${error ? "border-danger" : "border-border-default"}`}
                />
                <span className="pointer-events-none absolute inset-y-0 right-4 flex items-center text-body text-text-secondary">
                    원
                </span>
            </div>
            {error && (
                <p
                    id={errorId}
                    role="alert"
                    className="text-caption text-danger-text"
                >
                    {error}
                </p>
            )}
        </div>
    );
}
