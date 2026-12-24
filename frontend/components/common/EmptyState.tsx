import type { ReactNode } from "react";

/** 그래프 아이콘. 매출·목록의 빈 상태 기본값이다. */
const CHART_ICON = (
    <svg
        viewBox="0 0 24 24"
        aria-hidden="true"
        className="size-6"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
    >
        <path d="M4 20h16M7 16v-5M12 16V6M17 16v-8" />
    </svg>
);

/** 보여줄 내용이 없는 영역의 안내: 아이콘, 제목, 설명, 다음 행동. */
export function EmptyState({
    title,
    description,
    className = "",
    icon = CHART_ICON,
    action,
    plain = false,
}: {
    title: string;
    description: string;
    className?: string;
    icon?: ReactNode;
    /** 설명 아래 버튼·링크 */
    action?: ReactNode;
    /** 테두리 카드 없이 화면 가운데에 둔다(손님 화면). */
    plain?: boolean;
}) {
    return (
        <div
            className={`flex flex-col items-center justify-center gap-3 px-5 py-10 text-center ${plain ? "flex-1" : "rounded-xl border border-border-default"} ${className}`}
        >
            <span className="flex size-14 items-center justify-center rounded-full bg-bg-muted text-text-tertiary">
                {icon}
            </span>
            <p className="text-subheading font-bold text-text-primary">
                {title}
            </p>
            <p className="max-w-60 text-label text-text-secondary md:max-w-none">
                {description}
            </p>
            {action && <div className="mt-2">{action}</div>}
        </div>
    );
}
