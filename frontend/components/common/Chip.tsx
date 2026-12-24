import type { ReactNode } from "react";

interface ChipProps {
    selected: boolean;
    onSelect: () => void;
    children: ReactNode;
    /** pill: 목록 필터(기본), block: 대화상자 안 선택 칸(48px). */
    shape?: "pill" | "block";
    /** radio: 하나만 고르기(기본), checkbox: 여러 개 고르기. */
    role?: "radio" | "checkbox";
    disabled?: boolean;
}

const SHAPE_CLASS = {
    pill: {
        base: "h-10 rounded-full border px-4 text-label compact:h-9 compact:px-3",
        selected: "border-primary bg-primary text-text-on-primary",
        idle: "border-border-default bg-white text-text-secondary",
    },
    block: {
        base: "h-12 rounded-md border-2 px-2 text-body tabular-nums compact:h-10 compact:text-body-sm",
        selected: "border-primary bg-primary-subtle text-primary",
        idle: "border-border-strong bg-white text-text-button-secondary",
    },
};

/**
 * 선택 칩 1개(디자인 시스템 컴포넌트). 하나만 고르면 `role="radiogroup"`,
 * 여러 개를 고르면 `role="group"` 컨테이너 안에 둔다.
 */
export function Chip({
    selected,
    onSelect,
    children,
    shape = "pill",
    role = "radio",
    disabled,
}: ChipProps) {
    const classes = SHAPE_CLASS[shape];
    return (
        <button
            type="button"
            role={role}
            disabled={disabled}
            aria-checked={selected}
            onClick={onSelect}
            className={`shrink-0 whitespace-nowrap font-bold disabled:opacity-50 ${classes.base} ${selected ? classes.selected : classes.idle}`}
        >
            {children}
        </button>
    );
}
