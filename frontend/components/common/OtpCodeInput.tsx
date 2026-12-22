"use client";

import { useEffect, useId, useRef, useState } from "react";

const LENGTH = 6;

interface OtpCodeInputProps {
    value: string;
    onChange: (value: string) => void;
    /** 6자리가 차면 부른다. */
    onComplete: (value: string) => void;
    /** 확인 중에는 입력을 막되 포커스는 유지한다. */
    pending: boolean;
    error?: string;
    /** 틀림 안내가 없을 때 아래에 보이는 설명. */
    hint?: string;
}

/**
 * 6자리 코드 입력. 입력창은 하나이고 여섯 칸 모양은 그 값을 그려 보여 준다(붙여넣기·자동 완성 가능).
 */
export function OtpCodeInput({
    value,
    onChange,
    onComplete,
    pending,
    error,
    hint,
}: OtpCodeInputProps) {
    const inputRef = useRef<HTMLInputElement>(null);
    const messageId = useId();
    const [focused, setFocused] = useState(false);

    // 처음 열렸을 때와 틀려서 비워졌을 때 다시 입력할 수 있게 한다
    useEffect(() => {
        if (value === "") {
            inputRef.current?.focus();
        }
    }, [value, error]);

    function handleChange(raw: string) {
        const next = raw.replace(/\D/g, "").slice(0, LENGTH);
        if (pending || next === value) {
            return;
        }
        onChange(next);
        if (next.length === LENGTH) {
            onComplete(next);
        }
    }

    return (
        <div className="flex flex-col gap-4">
            <div className="relative">
                <input
                    ref={inputRef}
                    type="text"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    aria-label="6자리 코드"
                    aria-invalid={error ? true : undefined}
                    aria-describedby={messageId}
                    value={value}
                    readOnly={pending}
                    onChange={(event) => handleChange(event.target.value)}
                    onFocus={() => setFocused(true)}
                    onBlur={() => setFocused(false)}
                    // 글자가 보이지 않는 입력창이라 커서는 항상 끝에 둔다
                    onSelect={(event) => {
                        const end = event.currentTarget.value.length;
                        event.currentTarget.setSelectionRange(end, end);
                    }}
                    className="absolute inset-0 size-full text-body opacity-0"
                />
                <div aria-hidden="true" className="flex gap-2">
                    {Array.from({ length: LENGTH }, (_, index) => (
                        <span
                            key={index}
                            className={`flex h-14 min-w-0 flex-1 items-center justify-center rounded-md text-title-2 font-bold text-text-primary ${
                                error
                                    ? "border border-danger"
                                    : focused && index === value.length
                                      ? "border-2 border-primary"
                                      : "border border-border-strong"
                            }`}
                        >
                            {value[index]}
                        </span>
                    ))}
                </div>
            </div>
            {error ? (
                <p
                    id={messageId}
                    role="alert"
                    className="text-label text-danger-text"
                >
                    {error}
                </p>
            ) : (
                hint && (
                    <p
                        id={messageId}
                        className="text-caption text-text-tertiary"
                    >
                        {hint}
                    </p>
                )
            )}
        </div>
    );
}
