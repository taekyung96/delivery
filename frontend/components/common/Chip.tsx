import type { ReactNode } from "react";

interface ChipProps {
    selected: boolean;
    onSelect: () => void;
    children: ReactNode;
}

/**
 * 필터 칩 1개(디자인 시스템 컴포넌트). 여러 개를 `role="radiogroup"` 컨테이너 안에
 * `role="radio"`로 둔다(목록 상태 필터).
 */
export function Chip({ selected, onSelect, children }: ChipProps) {
    return (
        <button
            type="button"
            role="radio"
            aria-checked={selected}
            onClick={onSelect}
            className={`h-10 shrink-0 whitespace-nowrap rounded-full border px-4 text-label font-bold ${
                selected
                    ? "border-primary bg-primary text-text-on-primary"
                    : "border-border-default bg-white text-text-secondary"
            }`}
        >
            {children}
        </button>
    );
}
