import type { ReactNode } from "react";

export type BadgeVariant = "success" | "warning" | "danger" | "neutral";

/** 변형별 배경·글자색. 디자인 토큰만 쓴다. */
const VARIANT_CLASS: Record<BadgeVariant, string> = {
    success: "bg-success-surface text-success",
    warning: "bg-warning-surface text-warning-text",
    danger: "bg-danger-surface text-danger-text",
    neutral: "bg-bg-muted text-text-secondary",
};

interface BadgeProps {
    variant: BadgeVariant;
    children: ReactNode;
}

/**
 * 상태를 나타내는 작은 배지(디자인 시스템 컴포넌트). 색은 variant별 토큰 하나로 고정한다.
 */
export function Badge({ variant, children }: BadgeProps) {
    return (
        <span
            className={`inline-flex h-6 shrink-0 items-center whitespace-nowrap rounded-md px-2 text-caption font-bold ${VARIANT_CLASS[variant]}`}
        >
            {children}
        </span>
    );
}
