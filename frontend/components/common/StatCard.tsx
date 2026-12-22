import type { ReactNode } from "react";

/** 요약 값 카드 1장: 이름, 큰 값, 아래 보조 문구. */
export function StatCard({
    label,
    value,
    children,
}: {
    label: string;
    value: string;
    children: ReactNode;
}) {
    return (
        <div className="flex min-w-0 flex-col gap-1 rounded-xl border border-border-default p-4">
            <span className="text-label text-text-secondary">{label}</span>
            <strong className="text-heading font-bold break-all tabular-nums md:text-title-3">
                {value}
            </strong>
            <span className="text-caption text-text-secondary">{children}</span>
        </div>
    );
}
