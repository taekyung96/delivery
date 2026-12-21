import { useId, type InputHTMLAttributes } from "react";

/** TextField·SelectField·AmountField가 함께 쓰는 입력창 모양(높이 52px, 테두리·모서리). */
export const FIELD_CLASS =
    "h-13 rounded-md border bg-white px-4 text-body text-text-primary placeholder:text-text-placeholder focus:border-primary";

interface TextFieldProps extends InputHTMLAttributes<HTMLInputElement> {
    label: string;
    /** 입력값 오류 문구. 있으면 테두리를 danger로 바꾸고 aria로 연결한다. */
    error?: string;
}

/**
 * 라벨이 위에 붙은 한 줄 입력창.
 */
export function TextField({
    label,
    error,
    id,
    className = "",
    ...props
}: TextFieldProps) {
    const generatedId = useId();
    const inputId = id ?? generatedId;
    const errorId = `${inputId}-error`;

    return (
        <div className="flex flex-col gap-2">
            <label
                htmlFor={inputId}
                className="text-label font-medium text-text-secondary"
            >
                {label}
            </label>
            <input
                id={inputId}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? errorId : undefined}
                className={`${FIELD_CLASS} ${error ? "border-danger" : "border-border-default"} ${className}`}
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
