import type { ReactNode } from "react";

/**
 * 역할 공용 화면 본문 영역 (D7). 여백은 시안 기준으로 모바일 16px(위쪽 바 아래), 태블릿·PC 좌우·아래 24px(제목 줄 아래).
 */
export function PageBody({ children }: { children: ReactNode }) {
    return (
        <div className="flex flex-1 flex-col p-4 md:px-6 md:pt-0 md:pb-6">
            {children}
        </div>
    );
}
