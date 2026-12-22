import type { ReactNode } from "react";

/**
 * 목록 위의 필터 칩 + 기간 + 검색창 줄. 모바일은 검색·기간이 위, 칩이 아래다.
 */
export function ListToolbar({
    filters,
    period,
    search,
}: {
    filters: ReactNode;
    period?: ReactNode;
    search: ReactNode;
}) {
    return (
        <div className="flex flex-col-reverse gap-3 lg:flex-row lg:flex-wrap lg:items-center lg:justify-between">
            <div className="min-w-0">{filters}</div>
            {/* 모바일은 순서를 뒤집어 검색창이 왼쪽, 기간이 오른쪽이 된다 */}
            <div className="flex flex-row-reverse gap-2 md:flex-row md:justify-end lg:ml-auto">
                {period}
                <div className="min-w-0 flex-1 md:flex-none">{search}</div>
            </div>
        </div>
    );
}
