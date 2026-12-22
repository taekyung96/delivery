import type { ReactNode } from "react";

interface AuthCardProps {
    children: ReactNode;
    /** QR·복구 코드처럼 내용이 넓은 화면은 460px 카드를 쓴다. */
    wide?: boolean;
}

/**
 * 로그인·비밀번호 변경·설정·완료·만료 화면이 공통으로 쓰는 카드 레이아웃 (OwnerLogin 시안 규격).
 * 태블릿·PC(768px~): 회색 배경 가운데 400px 흰 카드(테두리·모서리 24px·안쪽 40px).
 * 모바일(768px 미만): 테두리 없는 화면 전체 흰 배경(안쪽 24px).
 * 자식으로 `<form className="contents">`를 넣으면 폼이 레이아웃에 영향을 주지 않고 카드의 flex 정렬을 그대로 쓴다.
 */
export function AuthCard({ children, wide = false }: AuthCardProps) {
    return (
        <main className="flex flex-1 items-center justify-center bg-white p-6 md:bg-bg-subtle">
            <div
                className={`flex w-full flex-col gap-4 md:rounded-3xl md:border md:border-border-default md:bg-white md:p-10 ${wide ? "max-w-115" : "max-w-100"}`}
            >
                {children}
            </div>
        </main>
    );
}
