"use client";

import { useId, type ChangeEvent } from "react";
import {
    COMPACT_FIELD_CLASS,
    FIELD_CLASS,
} from "@/components/common/TextField";

interface AmountFieldProps {
    label: string;
    id?: string;
    /** 숫자 값. 입력칸이 비어 있으면 null. */
    value: number | null;
    onChange: (value: number | null) => void;
    error?: string;
    disabled?: boolean;
    /** 줄지어 놓는 입력창 — 라벨은 화면에서 감추고 높이를 낮춘다. */
    compact?: boolean;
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
    compact = false,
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
                className={
                    compact
                        ? "sr-only"
                        : "text-label font-medium text-text-secondary"
                }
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
                    className={`${compact ? COMPACT_FIELD_CLASS : FIELD_CLASS} w-full ${compact ? "pr-8" : "pr-11"} text-right ${error ? "border-danger" : "border-border-default"}`}
                />
                <span
                    className={`pointer-events-none absolute inset-y-0 flex items-center text-text-secondary ${compact ? "right-3 text-body-sm" : "right-4 text-body"} compact:text-label`}
                >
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
