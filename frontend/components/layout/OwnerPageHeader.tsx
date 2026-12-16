import type { ReactNode } from "react";

interface OwnerPageHeaderProps {
    title: string;
    /** 오른쪽에 둘 안내 문구·버튼 등 (선택) */
    actions?: ReactNode;
}

/**
 * 사장님 화면 공통 본문 머리 줄. 왼쪽 제목, 오른쪽은 화면마다 다른 안내·버튼 자리.
 */
export function OwnerPageHeader({ title, actions }: OwnerPageHeaderProps) {
    return (
        <div className="flex h-18 shrink-0 items-center justify-between gap-4 px-6">
            <h1 className="text-title-3 font-bold text-text-primary">
                {title}
            </h1>
            {actions}
        </div>
    );
}
