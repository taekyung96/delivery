import type { ReactNode } from "react";

/**
 * 목록 위의 필터 칩 + 기간 + 검색창 줄. 모바일은 검색·기간이 위, 칩이 아래다.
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
    /** 모바일에서 칩을 위에, 기간(왼쪽)·검색창(오른쪽)을 아래에 둔다. */
    filtersFirst?: boolean;
}) {
    return (
        <div
            className={`flex gap-3 lg:flex-row lg:flex-wrap lg:items-center lg:justify-between ${filtersFirst ? "flex-col" : "flex-col-reverse"}`}
        >
            <div className="min-w-0">{filters}</div>
            {/* 모바일은 순서를 뒤집어 검색창이 왼쪽, 기간이 오른쪽이 된다 */}
            <div
                className={`flex gap-2 md:flex-row md:justify-end lg:ml-auto ${filtersFirst ? "flex-row" : "flex-row-reverse"}`}
            >
                {period}
                <div className="min-w-0 flex-1 md:flex-none">{search}</div>
            </div>
        </div>
    );
}
