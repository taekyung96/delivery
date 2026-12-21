import type { ReactNode } from "react";

interface PageHeaderProps {
    title: string;
    /** 오른쪽에 둘 안내 문구·버튼 등 (선택, 태블릿·PC에서만 보인다) */
    actions?: ReactNode;
}

/**
 * 역할 공용 화면 본문 머리 줄 (D7). 태블릿·PC(768px 이상)에서만 보여준다.
 * 모바일은 AppMobileTopBar가 같은 자리에 제목을 보여준다.
 * 화면별 모바일 전용 액션(예: 저장 버튼을 화면 아래 고정, 위쪽 바에 + 버튼 추가)은
 * 각 화면의 기능을 만들 때 더한다.
 */
export function PageHeader({ title, actions }: PageHeaderProps) {
    return (
        <div className="hidden h-18 shrink-0 items-center justify-between gap-4 px-6 md:flex">
            <h1 className="text-title-3 font-bold text-text-primary">
                {title}
            </h1>
            {actions}
        </div>
    );
}
