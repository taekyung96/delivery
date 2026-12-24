import Link from "next/link";
import type { ReactNode } from "react";

/** 결제 결과 화면의 뼈대: 닫기, 아이콘, 제목·설명, 내용, 아래 버튼. */
export function ResultScreen({
    icon,
    title,
    description,
    children,
    actions,
    closable = true,
}: {
    icon: ReactNode;
    title: string;
    description: ReactNode;
    children?: ReactNode;
    actions: ReactNode;
    closable?: boolean;
}) {
    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <div className="flex h-14 shrink-0 justify-end px-2">
                {closable && (
                    <Link
                        href="/"
                        aria-label="닫기"
                        className="flex size-11 items-center justify-center self-center text-text-secondary"
                    >
                        <svg
                            viewBox="0 0 24 24"
                            aria-hidden="true"
                            className="size-6"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="2"
                            strokeLinecap="round"
                        >
                            <path d="M6 6l12 12M18 6L6 18" />
                        </svg>
                    </Link>
                )}
            </div>
            <div
                role="status"
                className="flex flex-col items-center gap-5 px-6 pt-8 text-center"
            >
                {icon}
                <div className="flex flex-col gap-2">
                    <h1 className="text-title-2 font-bold">{title}</h1>
                    <p className="text-body text-text-secondary">
                        {description}
                    </p>
                </div>
            </div>
            <div className="flex flex-col gap-3 px-6 pt-8">{children}</div>
            <div className="mt-auto flex flex-col gap-3 p-6">{actions}</div>
        </main>
    );
}
