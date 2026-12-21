import Link from "next/link";
import type { ReactNode } from "react";

interface PageHeaderProps {
    /** 제목. 이름 + 상태 배지처럼 조합할 수 있게 ReactNode로 받는다. */
    title: ReactNode;
    /** 오른쪽에 둘 안내 문구·버튼 등 (선택, 태블릿·PC에서만 보인다) */
    actions?: ReactNode;
    /** 있으면 제목 왼쪽에 뒤로가기 아이콘 버튼(44px)을 둔다 — 사장님 주문 상세 시안(OwnerOrderDetail)과 같은 모양. */
    back?: { href: string; label: string };
}

/**
 * 역할 공용 화면 본문 머리 줄 (D7). 태블릿·PC(768px 이상)에서만 보여준다 — 72px 한 줄.
 * 모바일은 AppMobileTopBar가 같은 자리에 제목·뒤로가기를 보여준다(useMobileTopBar).
 */
export function PageHeader({ title, actions, back }: PageHeaderProps) {
    return (
        <div
            className={`hidden h-18 shrink-0 items-center justify-between gap-4 pr-6 md:flex ${back ? "pl-3" : "pl-6"}`}
        >
            <div className="flex min-w-0 items-center gap-2">
                {back && (
                    <Link
                        href={back.href}
                        aria-label={back.label}
                        className="flex size-11 shrink-0 items-center justify-center rounded-md text-text-primary hover:bg-bg-muted"
                    >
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
                            <path d="M15 5l-7 7 7 7" />
                        </svg>
                    </Link>
                )}
                <h1 className="flex min-w-0 items-center gap-2 text-title-3 font-bold text-text-primary">
                    {title}
                </h1>
            </div>
            {actions}
        </div>
    );
}
