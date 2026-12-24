import type { ReactNode } from "react";

/** 설정 한 줄: 이름·설명·보조 문구와 오른쪽 조작. */
export function SettingRow({
    title,
    description,
    meta,
    metaId,
    children,
}: {
    title: ReactNode;
    description: ReactNode;
    meta?: string;
    /** 보조 문구의 id. 조작 요소의 aria-describedby에 연결할 때 쓴다. */
    metaId?: string;
    children?: ReactNode;
}) {
    return (
        <div className="flex items-center gap-4 border-t border-bg-muted py-4 first:border-t-0">
            <div className="flex min-w-0 flex-1 flex-col gap-0.5">
                <strong className="flex flex-wrap items-center gap-2 text-body text-text-primary">
                    {title}
                </strong>
                <span className="text-body-sm text-text-secondary">
                    {description}
                </span>
                {meta && (
                    <span
                        id={metaId}
                        className="text-caption text-text-tertiary"
                    >
                        {meta}
                    </span>
                )}
            </div>
            {children}
        </div>
    );
}
