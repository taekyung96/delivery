import type { ReactNode } from "react";

/**
 * 목록 위의 필터 칩 + 기간 + 검색창 줄. 모바일은 위에서부터 기간, 검색창, 칩이다.
 */
export function ListToolbar({
    filters,
    period,
    search,
    filtersFirst = false,
}: {
    filters: ReactNode;
    period?: ReactNode;
    search: ReactNode;
    /** 모바일에서 칩을 맨 위에 둔다. */
    filtersFirst?: boolean;
}) {
    return (
        <div
            className={`flex gap-3 lg:flex-row lg:flex-wrap lg:items-center lg:justify-between ${filtersFirst ? "flex-col" : "flex-col-reverse"}`}
        >
            <div className="min-w-0">{filters}</div>
            <div className="flex min-w-0 flex-col gap-2 md:flex-row md:justify-end lg:ml-auto">
                {period}
                <div className="min-w-0">{search}</div>
            </div>
        </div>
    );
}
