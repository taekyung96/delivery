import type { ReactNode } from "react";

interface ChipProps {
    selected: boolean;
    onSelect: () => void;
    children: ReactNode;
    /** pill: 목록 필터(기본), block: 대화상자 안 선택 칸(48px). */
    shape?: "pill" | "block";
}

const SHAPE_CLASS = {
    pill: {
        base: "h-10 rounded-full border px-4 text-label",
        selected: "border-primary bg-primary text-text-on-primary",
        idle: "border-border-default bg-white text-text-secondary",
    },
    block: {
        base: "h-12 rounded-md border-2 px-2 text-body tabular-nums",
        selected: "border-primary bg-primary-subtle text-primary",
        idle: "border-border-strong bg-white text-text-button-secondary",
    },
};

/**
 * 필터 칩 1개(디자인 시스템 컴포넌트). 여러 개를 `role="radiogroup"` 컨테이너 안에
 * `role="radio"`로 둔다(목록 상태 필터).
 */
export function Chip({
    selected,
    onSelect,
    children,
    shape = "pill",
}: ChipProps) {
    const classes = SHAPE_CLASS[shape];
    return (
        <button
            type="button"
            role="radio"
            aria-checked={selected}
            onClick={onSelect}
            className={`shrink-0 whitespace-nowrap font-bold ${classes.base} ${selected ? classes.selected : classes.idle}`}
        >
            {children}
        </button>
    );
}
