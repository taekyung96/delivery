"use client";

import { useState, type ReactNode } from "react";

/**
 * 목록 위의 필터 칩 + 기간 + 검색창 줄. 모바일은 위에서부터 기간, 검색창, 칩이다.
 * 기간이 있으면 태블릿·PC도 조회 조건 줄과 칩 줄로 나누고 조건 줄 끝에 "초기화"를 둔다.
 */
export function ListToolbar({
    filters,
    period,
    search,
    onReset,
    filtersFirst = false,
}: {
    filters: ReactNode;
    period?: ReactNode;
    search: ReactNode;
    /** 조회 조건을 처음 값으로 되돌린다. 검색창은 여기서 다시 그려 비운다. */
    onReset?: () => void;
    /** 모바일에서 칩을 맨 위에 둔다. */
    filtersFirst?: boolean;
}) {
    const [resetCount, setResetCount] = useState(0);
    return (
        <div
            className={`flex gap-3 md:flex-col-reverse ${period ? "md:gap-4" : "lg:flex-row lg:flex-wrap lg:items-center lg:justify-between"} ${filtersFirst ? "flex-col" : "flex-col-reverse"}`}
        >
            <div className="min-w-0">{filters}</div>
            <div
                className={`flex min-w-0 flex-col gap-2 md:flex-row md:items-end ${period ? "" : "md:justify-end lg:ml-auto"}`}
            >
                {period}
                <div key={resetCount} className="min-w-0 md:w-70">
                    {search}
                </div>
                {onReset && (
                    <button
                        type="button"
                        onClick={() => {
                            onReset();
                            setResetCount((count) => count + 1);
                        }}
                        className="hidden h-13 shrink-0 items-center px-2 text-label text-text-secondary underline underline-offset-4 md:inline-flex compact:h-10"
                    >
                        초기화
                    </button>
                )}
            </div>
        </div>
    );
}
