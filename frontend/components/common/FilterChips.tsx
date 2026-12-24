import { Chip } from "@/components/common/Chip";

interface FilterChipsProps<T> {
    label: string;
    options: { value: T; label: string; count?: number }[];
    value: T;
    onChange: (value: T) => void;
    className?: string;
}

/** 목록 위의 상태 필터 칩 줄. 넘치면 가로로 스크롤한다. */
export function FilterChips<T>({
    label,
    options,
    value,
    onChange,
    className = "",
}: FilterChipsProps<T>) {
    return (
        <div
            role="radiogroup"
            aria-label={label}
            className={`scrollbar-none flex gap-2 overflow-x-auto ${className}`}
        >
            {options.map((option) => (
                <Chip
                    key={option.label}
                    selected={value === option.value}
                    onSelect={() => onChange(option.value)}
                >
                    {option.label}{" "}
                    {option.count !== undefined && (
                        <span className="font-medium opacity-80">
                            {option.count}
                        </span>
                    )}
                </Chip>
            ))}
        </div>
    );
}
