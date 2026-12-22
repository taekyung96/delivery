import type { ReactNode } from "react";

export type BadgeVariant =
    "primary" | "success" | "warning" | "danger" | "neutral";

/** 변형별 배경·글자색. 디자인 토큰만 쓴다. */
const VARIANT_CLASS: Record<BadgeVariant, string> = {
    primary: "bg-primary-subtle text-primary",
    success: "bg-success-surface text-success",
    warning: "bg-warning-surface text-warning-text",
    danger: "bg-danger-surface text-danger-text",
    neutral: "bg-bg-muted text-text-secondary",
};

const SIZE_CLASS = {
    medium: "h-6 px-2 text-caption",
    small: "h-5 px-1 text-micro",
};

interface BadgeProps {
    variant: BadgeVariant;
    /** small: 목록에서 이름 옆에 붙이는 크기. */
    size?: "medium" | "small";
    children: ReactNode;
}

/**
 * 상태·표시를 나타내는 작은 배지(디자인 시스템 컴포넌트). 색은 variant별 토큰 하나로 고정한다.
 */
export function Badge({ variant, size = "medium", children }: BadgeProps) {
    return (
        <span
            className={`inline-flex shrink-0 items-center whitespace-nowrap rounded-sm font-bold ${SIZE_CLASS[size]} ${VARIANT_CLASS[variant]}`}
        >
            {children}
        </span>
    );
}
