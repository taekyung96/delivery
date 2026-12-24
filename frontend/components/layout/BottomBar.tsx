"use client";

import type { ReactNode } from "react";
import { useToastBottomOffset } from "@/components/common/Toast";

/** 화면 아래에 붙는 주 버튼 줄. 모바일 토스트를 그 위로 띄운다. */
export function BottomBar({
    className = "",
    children,
}: {
    className?: string;
    children: ReactNode;
}) {
    useToastBottomOffset(true);
    return (
        <div
            className={`sticky bottom-0 z-10 mt-auto flex shrink-0 flex-col border-t border-bg-muted bg-white px-6 pt-3 pb-6 ${className}`}
        >
            {children}
        </div>
    );
}
