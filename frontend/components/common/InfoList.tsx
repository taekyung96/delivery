import { Fragment, type ReactNode } from "react";

/** "이름 - 값" 두 칸짜리 정보 목록. */
export function InfoList({ rows }: { rows: [string, ReactNode][] }) {
    return (
        <dl className="grid grid-cols-[120px_1fr] gap-x-3 gap-y-2 text-body-sm">
            {rows.map(([label, value]) => (
                <Fragment key={label}>
                    <dt className="text-text-tertiary">{label}</dt>
                    <dd className="min-w-0 wrap-break-word text-text-primary tabular-nums">
                        {value}
                    </dd>
                </Fragment>
            ))}
        </dl>
    );
}
