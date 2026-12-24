import { useId, type InputHTMLAttributes } from "react";

const BASE_CLASS =
    "rounded-md border bg-white text-text-primary placeholder:text-text-placeholder focus:border-primary";

/** 높이를 뺀 입력창 모양. 여러 줄 입력창처럼 높이가 다를 때 쓴다. */
export const FIELD_SHAPE_CLASS = `px-4 text-body compact:text-label ${BASE_CLASS}`;
/** TextField·AmountField가 함께 쓰는 입력창 모양(높이 52px, 사장님·운영자 PC 화면은 40px). */
export const FIELD_CLASS = `h-13 compact:h-10 ${FIELD_SHAPE_CLASS}`;
/** 표처럼 줄지어 놓는 입력창 모양(높이 44px, 사장님·운영자 PC 화면은 40px). */
export const COMPACT_FIELD_CLASS = `h-11 px-3 text-body-sm compact:h-10 compact:text-label ${BASE_CLASS}`;

interface TextFieldProps extends InputHTMLAttributes<HTMLInputElement> {
    label: string;
    /** 입력값 오류 문구. 있으면 테두리를 danger로 바꾸고 aria로 연결한다. */
    error?: string;
    /** 줄지어 놓는 입력창 — 라벨은 화면에서 감추고 높이를 낮춘다. */
    compact?: boolean;
}

/**
 * 라벨이 위에 붙은 한 줄 입력창.
 */
export function TextField({
    label,
    error,
    id,
    className = "",
    compact = false,
    ...props
}: TextFieldProps) {
    const generatedId = useId();
    const inputId = id ?? generatedId;
    const errorId = `${inputId}-error`;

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
            <input
                id={inputId}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? errorId : undefined}
                className={`${compact ? COMPACT_FIELD_CLASS : FIELD_CLASS} ${error ? "border-danger" : "border-border-default"} ${className}`}
                {...props}
            />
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
