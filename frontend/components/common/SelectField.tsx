import { useId, type SelectHTMLAttributes } from "react";
import { FIELD_CLASS } from "@/components/common/TextField";

interface SelectOption {
    value: string;
    label: string;
}

interface SelectFieldProps extends SelectHTMLAttributes<HTMLSelectElement> {
    label: string;
    options: SelectOption[];
    /** 아직 고르지 않았을 때 보여줄 빈 옵션 문구 */
    placeholder?: string;
    error?: string;
}

/**
 * 라벨이 위에 붙은 선택 상자. TextField와 같은 높이·테두리·모서리(FIELD_CLASS)를 쓴다.
 */
export function SelectField({
    label,
    options,
    placeholder,
    error,
    id,
    className = "",
    ...props
}: SelectFieldProps) {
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
            <select
                id={inputId}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? errorId : undefined}
                className={`${FIELD_CLASS} ${error ? "border-danger" : "border-border-default"} ${className}`}
                {...props}
            >
                {placeholder && <option value="">{placeholder}</option>}
                {options.map((option) => (
                    <option key={option.value} value={option.value}>
                        {option.label}
                    </option>
                ))}
            </select>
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
