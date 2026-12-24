import type { ReactNode } from "react";

/** 금액·주문 정보를 담는 상자(디자인 시스템 InfoCard). muted: 회색 바탕, outline: 테두리. */
export function InfoCard({
    variant = "muted",
    className = "",
    children,
}: {
    variant?: "muted" | "outline";
    className?: string;
    children: ReactNode;
}) {
    return (
        <div
            className={`flex flex-col gap-3 rounded-xl p-5 ${variant === "muted" ? "bg-bg-muted" : "border border-border-default"} ${className}`}
        >
            {children}
        </div>
    );
}

/** "이름 ........ 값" 한 줄. total은 구분선 아래 합계 줄이다. */
export function InfoRow({
    label,
    value,
    strong = false,
    total = false,
}: {
    label: string;
    value: ReactNode;
    strong?: boolean;
    total?: boolean;
}) {
    return (
        <div
            className={`flex justify-between gap-4 ${total ? "border-t border-border-default pt-3 text-body font-bold" : "text-body-sm"}`}
        >
            <span className={total ? "" : "text-text-secondary"}>{label}</span>
            <span
                className={`min-w-0 text-right wrap-break-word tabular-nums ${strong || total ? "font-bold" : "font-medium"}`}
            >
                {value}
            </span>
        </div>
    );
}
