"use client";

interface SegmentedControlProps<T> {
    label: string;
    options: { value: T; label: string }[];
    value: T;
    onChange: (value: T) => void;
    disabled?: boolean;
}

/** 몇 개 안 되는 값 중 하나를 고르는 칸 나눔 스위치. 라벨이 위에 붙는다. */
export function SegmentedControl<T extends string | boolean>({
    label,
    options,
    value,
    onChange,
    disabled,
}: SegmentedControlProps<T>) {
    return (
        <div className="flex flex-col gap-2">
            <span className="text-label font-medium text-text-secondary">
                {label}
            </span>
            <div
                role="radiogroup"
                aria-label={label}
                className="flex gap-1 rounded-md bg-bg-muted p-1"
            >
                {options.map((option) => (
                    <button
                        key={option.label}
                        type="button"
                        role="radio"
                        aria-checked={value === option.value}
                        disabled={disabled}
                        onClick={() => onChange(option.value)}
                        className={`h-11 compact:h-8 compact:text-label flex-1 rounded-sm text-body-sm font-bold ${value === option.value ? "bg-white text-primary shadow-sm" : "text-text-secondary"}`}
                    >
                        {option.label}
                    </button>
                ))}
            </div>
        </div>
    );
}
