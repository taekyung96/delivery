import { useId, type SelectHTMLAttributes } from "react";
import { FIELD_CLASS } from "@/components/common/TextField";

interface SelectFieldProps extends SelectHTMLAttributes<HTMLSelectElement> {
    /** 있으면 선택칸 위에 라벨을 그린다. 없으면 aria-label을 넘긴다. */
    label?: string;
}

/** 입력창 모양의 선택칸. */
export function SelectField({
    label,
    id,
    className = "",
    ...props
}: SelectFieldProps) {
    const generatedId = useId();
    const selectId = id ?? generatedId;
    const select = (
        <div className={`relative ${className}`}>
            <select
                id={selectId}
                className={`${FIELD_CLASS} w-full appearance-none border-border-default pr-11`}
                {...props}
            />
            <svg
                viewBox="0 0 24 24"
                aria-hidden="true"
                className="pointer-events-none absolute top-1/2 right-4 size-5 -translate-y-1/2 text-text-tertiary"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
            >
                <path d="M6 9l6 6 6-6" />
            </svg>
        </div>
    );
    if (!label) {
        return select;
    }
    return (
        <div className="flex flex-col gap-2">
            <label
                htmlFor={selectId}
                className="text-label font-medium text-text-secondary"
            >
                {label}
            </label>
            {select}
        </div>
    );
}
