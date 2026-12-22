import type { ReactNode } from "react";

/** 상세 화면의 카드 하나(제목 + 내용). */
export function SectionCard({
    title,
    action,
    className = "",
    children,
}: {
    title: string;
    /** 제목 오른쪽의 링크 등 */
    action?: ReactNode;
    className?: string;
    children: ReactNode;
}) {
    return (
        <section
            className={`flex flex-col gap-3 rounded-xl border border-border-default p-5 ${className}`}
        >
            <div className="flex items-center justify-between gap-2">
                <h2 className="text-subheading font-bold text-text-primary">
                    {title}
                </h2>
                {action}
            </div>
            {children}
        </section>
    );
}
